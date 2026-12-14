package com.kidslearn.api.controller.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kidslearn.api.entity.AppConfig;
import com.kidslearn.api.mapper.AppConfigMapper;
import com.kidslearn.api.service.AiService;
import com.kidslearn.api.service.impl.AdminOperationLogService;
import com.kidslearn.api.service.impl.QuestionAudioProperties;
import com.kidslearn.common.result.R;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AdminAiConfigControllerTest {

    @Test
    void listsProvidersWithoutReturningApiKeys() {
        AppConfigMapper mapper = mock(AppConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(
            config(1L, "ai.provider", "deepseek"),
            config(2L, "ai.deepseek.api_key", "secret-key"),
            config(3L, "ai.deepseek.base_url", "https://api.deepseek.com"),
            config(4L, "ai.deepseek.model", "deepseek-chat"),
            config(5L, "ai.timeout", "18")
        ));
        AdminAiConfigController controller = new AdminAiConfigController(
            mapper,
            mock(AdminOperationLogService.class),
            mock(AiService.class),
            mock(QuestionAudioProperties.class)
        );

        R<AdminAiConfigController.AiConfigResponse> result = controller.detail();

        assertEquals(200, result.getCode());
        assertEquals("deepseek", result.getData().getProvider());
        assertEquals(18, result.getData().getTimeout());
        AdminAiConfigController.ProviderConfig deepseek = result.getData().getCategories().stream()
            .flatMap(category -> category.getProviders().stream())
            .filter(item -> "deepseek".equals(item.getProvider()))
            .findFirst()
            .orElseThrow();
        assertTrue(deepseek.isApiKeyConfigured());
        assertEquals("", deepseek.getApiKey());
        assertEquals("https://api.deepseek.com", deepseek.getBaseUrl());
        assertEquals("deepseek-chat", deepseek.getModel());
    }

    @Test
    void savesActiveProviderAndProviderSettingsToDatabase() {
        AppConfigMapper mapper = mock(AppConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(
            config(1L, "ai.provider", "deepseek"),
            config(2L, "ai.timeout", "15")
        ));
        AdminOperationLogService logService = mock(AdminOperationLogService.class);
        AiService aiService = mock(AiService.class);
        AdminAiConfigController controller = new AdminAiConfigController(
            mapper, logService, aiService, mock(QuestionAudioProperties.class));
        AdminAiConfigController.AiConfigRequest request = new AdminAiConfigController.AiConfigRequest();
        request.setProvider("openai");
        request.setTimeout(30);
        request.setProviders(List.of(provider("openai", true, "https://api.openai.com", "gpt-4o-mini", "sk-new")));

        R<Void> result = controller.save(request);

        assertEquals(200, result.getCode());
        ArgumentCaptor<AppConfig> updateCaptor = ArgumentCaptor.forClass(AppConfig.class);
        verify(mapper, org.mockito.Mockito.atLeastOnce()).updateById(updateCaptor.capture());
        assertTrue(updateCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.provider".equals(item.getConfigKey()) && "openai".equals(item.getConfigValue())));
        assertTrue(updateCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.timeout".equals(item.getConfigKey()) && "30".equals(item.getConfigValue())));

        ArgumentCaptor<AppConfig> insertCaptor = ArgumentCaptor.forClass(AppConfig.class);
        verify(mapper, org.mockito.Mockito.atLeastOnce()).insert(insertCaptor.capture());
        assertTrue(insertCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.openai.api_key".equals(item.getConfigKey()) && "sk-new".equals(item.getConfigValue())));
        assertTrue(insertCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.openai.base_url".equals(item.getConfigKey()) && "https://api.openai.com".equals(item.getConfigValue())));
        assertTrue(insertCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.openai.model".equals(item.getConfigKey()) && "gpt-4o-mini".equals(item.getConfigValue())));
        verify(logService).write("ai-config", "save", "app-config", null, "saved");
        verify(aiService).clearCache();
    }

    @Test
    void blankApiKeyDoesNotOverwriteStoredSecret() {
        AppConfigMapper mapper = mock(AppConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(
            config(1L, "ai.provider", "deepseek"),
            config(2L, "ai.deepseek.api_key", "old-secret")
        ));
        AdminAiConfigController controller = new AdminAiConfigController(
            mapper,
            mock(AdminOperationLogService.class),
            mock(AiService.class),
            mock(QuestionAudioProperties.class)
        );
        AdminAiConfigController.AiConfigRequest request = new AdminAiConfigController.AiConfigRequest();
        request.setProvider("deepseek");
        request.setTimeout(15);
        request.setProviders(List.of(provider("deepseek", true, "https://api.deepseek.com", "deepseek-chat", "")));

        R<Void> result = controller.save(request);

        assertEquals(200, result.getCode());
        ArgumentCaptor<AppConfig> updateCaptor = ArgumentCaptor.forClass(AppConfig.class);
        verify(mapper, org.mockito.Mockito.atLeastOnce()).updateById(updateCaptor.capture());
        assertFalse(updateCaptor.getAllValues().stream()
            .anyMatch(item -> "ai.deepseek.api_key".equals(item.getConfigKey())));
    }

    @Test
    void deletionSurvivesReloadForBuiltInAndCustomProvidersWithoutChangingKeys() {
        AppConfigMapper mapper = mock(AppConfigMapper.class);
        Map<String, AppConfig> store = new LinkedHashMap<>();
        for (AppConfig c : List.of(
            config(1L, "ai.provider", "deepseek"),
            config(2L, "ai.image.provider", "zhipu"),
            config(3L, "ai.custom-one.api_key", "existing-fake-secret"),
            config(4L, "tts.demo.voice", "synthetic-voice"),
            config(5L, "tts.demo.enabled", "1")
        )) store.put(c.getConfigKey(), c);
        when(mapper.selectList(any())).thenAnswer(call -> List.copyOf(store.values()));
        when(mapper.insert(any(AppConfig.class))).thenAnswer(call -> {
            AppConfig c = call.getArgument(0);
            c.setId(100L + store.size());
            store.put(c.getConfigKey(), c);
            return 1;
        });
        AdminAiConfigController controller = new AdminAiConfigController(mapper, mock(AdminOperationLogService.class),
            mock(AiService.class), mock(QuestionAudioProperties.class));
        assertTrue(hasProvider(controller, "text", "custom-one"));
        assertTrue(hasProvider(controller, "text", "openai"));
        assertFalse(hasProvider(controller, "text", "image"));
        assertEquals(1L, controller.detail().getData().getCategories().stream()
            .filter(c -> "tts".equals(c.getType())).flatMap(c -> c.getProviders().stream())
            .filter(p -> "demo".equals(p.getProvider())).count());

        AdminAiConfigController.AiConfigRequest request = new AdminAiConfigController.AiConfigRequest();
        request.setRemovedProviders(List.of(removed("text", "custom-one"), removed("text", "openai"), removed("tts", "demo")));
        assertEquals(200, controller.save(request).getCode());
        assertFalse(hasProvider(controller, "text", "custom-one"));
        assertFalse(hasProvider(controller, "text", "openai"));
        assertFalse(hasProvider(controller, "tts", "demo"));
        assertTrue(hasProvider(controller, "text", "deepseek"));
        assertEquals("0", store.get("ai.custom-one.enabled").getConfigValue());
        assertEquals("existing-fake-secret", store.get("ai.custom-one.api_key").getConfigValue());
        assertEquals("zhipu", store.get("ai.image.provider").getConfigValue());
        assertEquals(200, controller.save(request).getCode());

        AdminAiConfigController.AiConfigRequest restore = new AdminAiConfigController.AiConfigRequest();
        restore.setProviders(List.of(provider("custom-one", true, "https://example.invalid", "model", "")));
        assertEquals(200, controller.save(restore).getCode());
        assertTrue(hasProvider(controller, "text", "custom-one"));
        assertEquals("existing-fake-secret", store.get("ai.custom-one.api_key").getConfigValue());
    }

    @Test
    void refusesToRemoveDefaultOrApplyPartOfAnInvalidRequest() {
        AppConfigMapper mapper = mock(AppConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(config(1L, "ai.provider", "deepseek")));
        AdminAiConfigController controller = new AdminAiConfigController(mapper, mock(AdminOperationLogService.class),
            mock(AiService.class), mock(QuestionAudioProperties.class));
        AdminAiConfigController.AiConfigRequest request = new AdminAiConfigController.AiConfigRequest();
        request.setTimeout(60);
        request.setRemovedProviders(List.of(removed("text", "deepseek")));
        assertFalse(controller.save(request).getCode() == 200);
        request.setProvider("missing");
        assertFalse(controller.save(request).getCode() == 200);
        verify(mapper, org.mockito.Mockito.never()).insert(any(AppConfig.class));
        verify(mapper, org.mockito.Mockito.never()).updateById(any(AppConfig.class));
        request.setProvider("openai");
        assertEquals(200, controller.save(request).getCode());
    }

    private static boolean hasProvider(AdminAiConfigController controller, String category, String provider) {
        return controller.detail().getData().getCategories().stream().filter(c -> category.equals(c.getType()))
            .flatMap(c -> c.getProviders().stream()).anyMatch(p -> provider.equals(p.getProvider()));
    }

    private static AdminAiConfigController.RemovedProvider removed(String category, String provider) {
        var removal = new AdminAiConfigController.RemovedProvider();
        removal.setCategory(category);
        removal.setProvider(provider);
        return removal;
    }

    private static AppConfig config(Long id, String key, String value) {
        AppConfig config = new AppConfig();
        config.setId(id);
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }

    private static AdminAiConfigController.ProviderConfig provider(
        String provider,
        boolean enabled,
        String baseUrl,
        String model,
        String apiKey
    ) {
        AdminAiConfigController.ProviderConfig config = new AdminAiConfigController.ProviderConfig();
        config.setProvider(provider);
        config.setEnabled(enabled);
        config.setBaseUrl(baseUrl);
        config.setModel(model);
        config.setApiKey(apiKey);
        return config;
    }
}

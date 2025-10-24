package com.ts.auto.ai;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ts.auto.ai.incabinagent.service.bean.PropertyConfig;
import com.ts.auto.ai.incabinagent.service.utils.LocateUtil;
import com.ts.auto.ai.incabinagent.service.utils.LogUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class PropertyManager {
    private static final String TAG = "PropertyManager";
    private static final String DEFAULT_CONFIG_FILE
            = "/system/etc/greet_config/inCabin_config.json";
    private static final String ASSET_CONFIG_FILE = "inCabin_config.json";

    private static final AtomicReference<PropertyManager> INSTANCE = new AtomicReference<>();

    private final Context applicationContext;
    private PropertyConfig config;
    private final Gson gson;

    private PropertyManager(Context context) {
        this.applicationContext = context.getApplicationContext();
        this.gson = new GsonBuilder().create();
        loadConfig();
    }

    public static PropertyManager getInstance(Context context) {
        if (INSTANCE.get() == null) {
            synchronized (PropertyManager.class) {
                if (INSTANCE.get() == null) {
                    INSTANCE.set(new PropertyManager(context));
                }
            }
        }
        return INSTANCE.get();
    }

    /**
     * 按优先级加载配置.
     */
    private void loadConfig() {
        // 首先尝试从系统路径加载
        if (loadFromSystemPath()) {
            LogUtil.i(TAG, "成功从系统路径加载配置");
            return;
        }

        // 系统路径加载失败，尝试从资源目录加载
        if (loadFromAssets()) {
            LogUtil.i(TAG, "成功从资源目录加载配置");
            return;
        }

        // 所有加载方式都失败，创建默认配置
        LogUtil.w(TAG, "所有配置加载方式均失败，使用默认配置");
        this.config = new PropertyConfig();
    }

    /**
     * 从系统路径加载配置.
     * @return 是否成功加载
     */
    private boolean loadFromSystemPath() {
        try {
            File configFile = new File(DEFAULT_CONFIG_FILE);
            if (!configFile.exists() || !configFile.canRead()) {
                LogUtil.w(TAG, "系统配置文件不存在或无法读取: " + DEFAULT_CONFIG_FILE);
                return false;
            }

            String jsonConfig = readJsonFromFile(DEFAULT_CONFIG_FILE);
            if (jsonConfig != null) {
                PropertyConfig newConfig = gson.fromJson(jsonConfig, PropertyConfig.class);
                if (newConfig != null) {
                    this.config = newConfig;
                    LogUtil.i(TAG, "加载系统配置成功: " + config);
                    return true;
                }
            }
            LogUtil.e(TAG, "加载系统配置失败: 配置文件解析错误");
            return false;
        } catch (Exception e) {
            LogUtil.e(TAG, "加载系统配置异常", e);
            return false;
        }
    }

    /**
     * 从assets目录加载配置.
     * @return 是否成功加载
     */
    private boolean loadFromAssets() {
        try {
            String jsonConfig = readJsonFromAssets(ASSET_CONFIG_FILE);
            if (jsonConfig != null) {
                PropertyConfig newConfig = gson.fromJson(jsonConfig, PropertyConfig.class);
                if (newConfig != null) {
                    this.config = newConfig;
                    LogUtil.i(TAG, "加载资源配置成功: " + config);
                    return true;
                }
            }
            LogUtil.e(TAG, "加载资源配置失败: 配置文件解析错误或不存在");
            return false;
        } catch (Exception e) {
            LogUtil.e(TAG, "加载资源配置异常", e);
            return false;
        }
    }

    /**
     * 从指定路径的配置文件加载配置.
     * @param configPath 配置文件路径
     * @return 是否加载成功
     */
    public boolean loadConfig(String configPath) {
        try {
            String jsonConfig = readJsonFromFile(configPath);
            if (jsonConfig != null) {
                PropertyConfig newConfig = gson.fromJson(jsonConfig, PropertyConfig.class);
                if (newConfig != null) {
                    this.config = newConfig;
                    LogUtil.i(TAG, "加载配置成功: " + config);
                    return true;
                }
            }
            LogUtil.e(TAG, "加载配置失败: 配置文件解析错误");
            return false;
        } catch (Exception e) {
            LogUtil.e(TAG, "加载配置异常", e);
            return false;
        }
    }

    /**
     * 从assets目录读取JSON文件内容.
     * @param filePath 文件路径
     * @return JSON字符串
     */
    private String readJsonFromAssets(String filePath) {
        StringBuilder stringBuilder = new StringBuilder();
        try (InputStream inputStream = applicationContext.getAssets().open(filePath);
             BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream))) {

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                stringBuilder.append(line);
            }
            return stringBuilder.toString();
        } catch (IOException e) {
            LogUtil.e(TAG, "读取资源配置文件失败: " + filePath, e);
            return null;
        }
    }

    /**
     * 从系统目录读取JSON文件内容.
     * @param filePath 文件路径
     * @return JSON字符串
     */
    private String readJsonFromFile(String filePath) {
        StringBuilder stringBuilder = new StringBuilder();
        try (InputStream inputStream = Files.newInputStream(Paths.get(filePath));
             BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream))) {

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                stringBuilder.append(line);
            }
            return stringBuilder.toString();
        } catch (IOException e) {
            LogUtil.e(TAG, "读取配置文件失败: " + filePath, e);
            return null;
        }
    }

    /**
     * 获取当前配置.
     * @return PropertyConfig实例
     */
    public PropertyConfig getConfig() {
        return config;
    }

    /**
     * 更新配置.
     * @param newConfig 新的配置对象
     */
    public void updateConfig(PropertyConfig newConfig) {
        if (newConfig != null) {
            this.config = newConfig;
            LogUtil.i(TAG, "配置已更新: " + config);
        }
    }

    /**
     * 获取模型参数.
     * @return 模型参数对象
     */
    public PropertyConfig.ModelParams getModelParams() {
        return config.getModel_params();
    }

    /**
     * 获取最大帧重试次数.
     * @return 最大帧重试次数
     */
    public int getMaxFrameRetryCount() {
        return config.getMax_frame_retry_count();
    }

    /**
     * 获取帧重试延迟毫秒数.
     * @return 帧重试延迟毫秒数
     */
    public int getFrameRetryDelayMs() {
        return config.getFrame_retry_delay_ms();
    }

    /**
     * 获取手势最小分数.
     * @return 手势最小分数
     */
    public double getStopScoreMin() {
        return config.getStop_score_min();
    }

    /**
     * 获取最大手势重试次数.
     * @return 最大手势重试次数
     */
    public int getMaxGestureRetryCount() {
        return config.getMax_gesture_retry_count();
    }

    /**
     * 获取手势重试延迟毫秒数.
     * @return 手势重试延迟毫秒数
     */
    public int getGestureRetryDelayMs() {
        return config.getGesture_retry_delay_ms();
    }

    /**
     * 获取指定类型的模型信息.
     * @param type 模型类型
     * @return 对应的模型信息，如果未找到则返回null
     */
    public PropertyConfig.Model getModelInfo(String type) {
        PropertyConfig.ModelParams modelParams = config.getModel_params();
        for (PropertyConfig.Model model : modelParams.getModels()) {
            if (model.getType().equals(type)) {
                return model;
            }
        }
        return null;
    }

    /**
     * 获取提示词.
     * @return 提示词
     */
    public String getPromptWords(String modelType, String promptType) {
        PropertyConfig.ModelParams modelParams = config.getModel_params();
        for (PropertyConfig.Model model : modelParams.getModels()) {
            if (model.getType().equals(modelType)) {
                for (PropertyConfig.Prompt prompt : model.getPromptList()) {
                    if (prompt.getType().equals(promptType)) {
                        if (LocateUtil.getInstance().getLocate().equals(LocateUtil.LANGUAGE_ZH)) {
                            return prompt.getPromptZh();
                        } else {
                            return prompt.getPromptEn();
                        }
                    }
                }
            }
        }
        return "";
    }


    public PropertyConfig.Condition getCondition(String type) {
        for (PropertyConfig.Condition condition : config.getConditions()) {
            if (condition.getType().equals(type)) {
                return condition;
            }
        }
        LogUtil.e(TAG, "未找到类型为" + type + "的配置");
        return null;
    }

    public PropertyConfig.Decision getDecision(String type) {
        for (PropertyConfig.Decision decision : config.getDecisions()) {
            if (decision.getType().equals(type)) {
                return decision;
            }
        }
        LogUtil.e(TAG, "未找到类型为" + type + "的配置");
        return null;
    }

    public int getWidth() {
        return config.getWidth();
    }

    public int getHeight() {
        return config.getHeight();
    }

    public List<String> getEnvList() {
        return config.getEnvList();
    }

    /**
     * 将当前配置保存为JSON字符串.
     * @return JSON字符串
     */
    public String toJson() {
        if (config != null) {
            return gson.toJson(config);
        }
        return "{}";
    }
}

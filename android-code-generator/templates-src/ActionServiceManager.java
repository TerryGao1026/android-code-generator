
package com.ts.auto.ai;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonObject;
import com.ts.auto.ai.actionservice.aidl.ISubscriber;
import com.ts.auto.ai.actionservice.sdk.ActionService;
import com.ts.auto.ai.actionservice.sdk.SourceType;
import com.ts.auto.ai.incabinagent.service.bean.ActionData;
import com.ts.auto.ai.incabinagent.service.bean.SceneCard;
import com.ts.auto.ai.incabinagent.service.utils.GsonUtil;
import com.ts.auto.ai.incabinagent.service.utils.LogUtil;
import com.ts.auto.ai.incabinagent.service.utils.UUIDUtil;
import com.ts.auto.ai.incabinagent.service.weather.AiRequestBody;

public class ActionServiceManager {
    private static final String TAG = "ActionServiceManager";
    private final ActionService actionService;
    private volatile static ActionServiceManager INSTANCE;
    private boolean isInitialized = false;

    public static ActionServiceManager getInstance() {
        if (INSTANCE == null) {
            synchronized (ActionServiceManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new ActionServiceManager();
                }
            }
        }
        return INSTANCE;
    }

    private ActionServiceManager() {
        actionService = ActionService.getInstance();
    }

    public void init(Context context) {
        if (context == null) {
            LogUtil.e(TAG, "init failed");
            return;
        }
        Context appContext = context.getApplicationContext();
        actionService.initialize(appContext, -1);
        isInitialized = true;
        LogUtil.d(TAG, "init success");
    }

    public void unInit() {
        isInitialized = false;
    }

    /**
     * 处理 AI 意图.
     *
     * @param asrId      ASR识别ID
     * @param sourceType 来源类型
     * @param intent     意图内容
     */
    public void handleAiIntent(String asrId, int sourceType, String intent) {
        LogUtil.d(TAG, "handleAiIntent asrId: " + asrId + " sourceType: "
                + sourceType + " intent: " + intent);
        if (!isInitialized) {
            LogUtil.e(TAG, "handleAiIntent failed: not initialized");
            return;
        }
        if (intent == null || intent.isEmpty()) {
            LogUtil.e(TAG, "handleAiIntent failed, intent is null or empty");
            return;
        }
        actionService.handleAiIntent(asrId, sourceType, intent);
    }

    /**
     * 请求.
     *
     * @param intent     意图
     * @param body       请求体
     * @param subscriber 回调
     */
    public void request(String intent, String body, ISubscriber.Stub subscriber) {
        Log.i(TAG, "request: " + body);
        AiRequestBody aiRequestBody = new AiRequestBody();
        aiRequestBody.setIntent(intent);
        aiRequestBody.setQuery(body);
        actionService.request(String.valueOf(System.currentTimeMillis()), GsonUtil.objectToString(aiRequestBody), subscriber);
    }

    /**
     * 通过 ActionService 控制手机音乐播放.
     *
     * @param type 控制类型
     */
    public void callActionServiceOfPhone(String type) {
        LogUtil.d(TAG, "callActionServiceOfPhone type: " + type);
        String asrId = UUIDUtil.generateUUID();
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("action", type);
        jsonObject.addProperty("id", asrId);
        jsonObject.addProperty("content", "");
        jsonObject.addProperty("isEnd", true);
        ActionData actionData = new ActionData();
        actionData.setIntentType("MEDIA_PLAY");
        actionData.setIntent("music_control");
        actionData.setData(jsonObject.toString());
        handleAiIntent(asrId, SourceType.SOURCE_TYPE_CLOUD.getValue(), actionData.toJsonStr());
    }

    /**
     * 发送图像给MB sdk执行.
     *
     * @param uri 图像URI
     */
    public void sendImageCaptured(String uri) {
        JsonObject eventJson = new JsonObject();
        eventJson.addProperty("uri", uri);
        eventJson.addProperty("mode", "MPIC");
        eventJson.addProperty("action", "onImageCaptured");
        callActionService(eventJson);
    }

    /**
     * 发送VLM响应完成给MB sdk执行.
     *
     * @param responseJson 响应JSON字符串
     */
    public void sendVlmResponseComplete(String responseJson) {
        JsonObject eventJson = new JsonObject();
        eventJson.addProperty("responseJson", responseJson);
        eventJson.addProperty("mode", "MPIC");
        eventJson.addProperty("action", "onVLMResponseComplete");
        callActionService(eventJson);
    }

    /**
     * 调用 ActionService.
     *
     * @param eventJson 事件 JSON 对象
     */
    public void callActionService(JsonObject eventJson) {
        String asrId = UUIDUtil.generateUUID();

        SceneCard sceneCard = new SceneCard();
        sceneCard.setTts(asrId, "", true);
        sceneCard.setEvent(eventJson);
        ActionData actionData = new ActionData();
        actionData.setIntentType("AbacusSdk");
        actionData.setIntent("AbacusSdk");
        actionData.setData(sceneCard.toJsonStr());

        handleAiIntent(asrId, SourceType.SOURCE_TYPE_CLOUD.getValue(), actionData.toJsonStr());
    }
}

/*
 * Copyright (c) 2018-2025 ThunderSoft
 * All Rights Reserved by Thunder Software Technology Co., Ltd and its affiliates.
 * You may not use, copy, distribute, modify, transmit in any form this file
 * except in compliance with ThunderSoft in writing by applicable law.
 */
package com.ts.auto.ai.incabinagent.service.control;

import android.os.MemoryFile;
import android.os.ParcelFileDescriptor;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.ts.auto.ai.actionservice.sdk.SourceType;
import com.ts.auto.ai.incabinagent.service.InCabinApplication;
import com.ts.auto.ai.incabinagent.service.bean.AcEvent;
import com.ts.auto.ai.incabinagent.service.bean.ActionData;
import com.ts.auto.ai.incabinagent.service.bean.FaceEventBody;
import com.ts.auto.ai.incabinagent.service.bean.PropertyConfig;
import com.ts.auto.ai.incabinagent.service.bean.RequestBean;
import com.ts.auto.ai.incabinagent.service.bean.SceneCard;
import com.ts.auto.ai.incabinagent.service.bean.TtsData;
import com.ts.auto.ai.incabinagent.service.manager.ActionServiceManager;
import com.ts.auto.ai.incabinagent.service.manager.ModelCoreManager;
import com.ts.auto.ai.incabinagent.service.manager.PerceptionServiceManager;
import com.ts.auto.ai.incabinagent.service.manager.PropertyManager;
import com.ts.auto.ai.incabinagent.service.utils.GsonUtil;
import com.ts.auto.ai.incabinagent.service.utils.UUIDUtil;
import com.ts.auto.ai.modelcore.sdk.IMCRequestListener;
import com.ts.auto.ai.modelcore.sdk.MCPriority;
import com.ts.auto.ai.modelcore.sdk.MCTask;
import com.ts.auto.ai.perception.sdk.constants.EventName;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileDescriptor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.UUID;

public class BaseControl {
    protected static final String TAG = "BaseControl";
    private static final String CAR_CONTROL = "car_control";
    protected volatile boolean canRequest = false;
    protected PropertyManager mProperty;
    protected PropertyConfig.Model mVlmModel;
    protected PropertyConfig.Model mLlmModel;
    protected String mPicId;
    protected String mBase64;

    // ASR相关常量：zone=1代表主驾；timeout=0代表识别一次后结束
    protected static final int ASR_ZONE_DRIVER = 1;
    protected static final int ASR_TIMEOUT_ONCE = 0;

    // 颜色信号常量
    protected static final int SIGNAL_WHITE = 15;
    protected static final int SIGNAL_BLACK = 13;
    protected static final int SIGNAL_BLUE = 1;
    protected static final int SIGNAL_GREEN = 8;
    protected static final int SIGNAL_YELLOW = 11;
    protected static final int SIGNAL_PURPLE = 9;
    protected static final int SIGNAL_RED = 5;
    protected static final int SIGNAL_PINK = 2;
    protected static final int SIGNAL_GRAY = 17;

    protected final HashMap<String, Integer> mColorMap = new HashMap<String, Integer>() {
        {
            put("white", SIGNAL_WHITE);
            put("black", SIGNAL_BLACK);
            put("blue", SIGNAL_BLUE);
            put("green", SIGNAL_GREEN);
            put("yellow", SIGNAL_YELLOW);
            put("purple", SIGNAL_PURPLE);
            put("red", SIGNAL_RED);
            put("pink", SIGNAL_PINK);
            put("gray", SIGNAL_GRAY);
            put("brown", SIGNAL_RED);      // 棕色归为红色
            put("orange", SIGNAL_RED);     // 橙色归为红色
            put("cyan", SIGNAL_BLUE);      // 青色归为蓝色
            put("skyblue", SIGNAL_BLUE);   // 天蓝归为蓝色
            put("navy", SIGNAL_BLUE);      // 藏青归为蓝色
            put("lime", SIGNAL_GREEN);     // 浅绿归为绿色
            put("olive", SIGNAL_GREEN);    // 橄榄绿归为绿色
            put("gold", SIGNAL_YELLOW);    // 金色归为黄色
            put("beige", SIGNAL_WHITE);    // 米色归为白色
            put("silver", SIGNAL_GRAY);    // 银色归为灰色
            put("maroon", SIGNAL_RED);     // 栗色归为红色
            put("magenta", SIGNAL_PURPLE); // 品红归为紫色
            put("violet", SIGNAL_PURPLE);  // 紫罗兰归为紫色
            put("indigo", SIGNAL_BLUE);    // 靛蓝归为蓝色
            put("teal", SIGNAL_BLUE);      // 蓝绿色归为蓝色
            put("khaki", SIGNAL_YELLOW);   // 卡其归为黄色
            put("amber", SIGNAL_YELLOW);   // 琥珀归为黄色
            put("coral", SIGNAL_RED);      // 珊瑚归为红色
            put("peach", SIGNAL_PINK);     // 桃色归为粉色
            put("lavender", SIGNAL_PURPLE);// 薰衣草归为紫色
            put("mint", SIGNAL_GREEN);     // 薄荷归为绿色
            put("charcoal", SIGNAL_BLACK); // 炭灰归为黑色

            // 中文等价键，取值与英文保持一致
            put("白", SIGNAL_WHITE);
            put("白色", SIGNAL_WHITE);
            put("黑", SIGNAL_BLACK);
            put("黑色", SIGNAL_BLACK);
            put("蓝", SIGNAL_BLUE);
            put("蓝色", SIGNAL_BLUE);
            put("绿", SIGNAL_GREEN);
            put("绿色", SIGNAL_GREEN);
            put("黄", SIGNAL_YELLOW);
            put("黄色", SIGNAL_YELLOW);
            put("紫", SIGNAL_PURPLE);
            put("紫色", SIGNAL_PURPLE);
            put("红", SIGNAL_RED);
            put("红色", SIGNAL_RED);
            put("粉", SIGNAL_PINK);
            put("粉色", SIGNAL_PINK);
            put("灰", SIGNAL_GRAY);
            put("灰色", SIGNAL_GRAY);

            put("棕色", SIGNAL_RED);
            put("橙色", SIGNAL_RED);
            put("青色", SIGNAL_BLUE);
            put("天蓝", SIGNAL_BLUE);
            put("天蓝色", SIGNAL_BLUE);
            put("藏青", SIGNAL_BLUE);
            put("藏青色", SIGNAL_BLUE);
            put("海军蓝", SIGNAL_BLUE);
            put("浅绿", SIGNAL_GREEN);
            put("浅绿色", SIGNAL_GREEN);
            put("柠檬绿", SIGNAL_GREEN);
            put("橄榄绿", SIGNAL_GREEN);
            put("金色", SIGNAL_YELLOW);
            put("米色", SIGNAL_WHITE);
            put("银色", SIGNAL_GRAY);
            put("栗色", SIGNAL_RED);
            put("品红", SIGNAL_PURPLE);
            put("洋红", SIGNAL_PURPLE);
            put("紫罗兰", SIGNAL_PURPLE);
            put("靛蓝", SIGNAL_BLUE);
            put("蓝绿色", SIGNAL_BLUE);
            put("水鸭色", SIGNAL_BLUE); // teal
            put("卡其", SIGNAL_YELLOW);
            put("卡其色", SIGNAL_YELLOW);
            put("琥珀", SIGNAL_YELLOW);
            put("琥珀色", SIGNAL_YELLOW);
            put("珊瑚", SIGNAL_RED);
            put("珊瑚色", SIGNAL_RED);
            put("桃色", SIGNAL_PINK);
            put("桃粉", SIGNAL_PINK);
            put("薰衣草", SIGNAL_PURPLE);
            put("薰衣草色", SIGNAL_PURPLE);
            put("淡紫色", SIGNAL_PURPLE);
            put("薄荷绿", SIGNAL_GREEN);
            put("炭灰", SIGNAL_BLACK);
            put("炭灰色", SIGNAL_BLACK);
            put("木炭灰", SIGNAL_BLACK);
        }
    };

    public BaseControl() {
        mProperty = PropertyManager.getInstance(InCabinApplication.getInstance());
        mVlmModel = mProperty.getModelInfo(PropertyConfig.VLM_TYPE);
        mLlmModel = mProperty.getModelInfo(PropertyConfig.LLM_TYPE);
    }

    protected void request(RequestBean bean) {
        MCTask gestureTask = MCTask.build()
                .usage(mLlmModel.getModel())
                .stream(bean.isStream())
                .priority(bean.getPriority())
                .param(bean.getJsonObject().toString());

        ModelCoreManager.getInstance().requestPfd(gestureTask,
                bean.getListener(), bean.getParcelFileDescriptor());
    }

    protected void request(IMCRequestListener listener, JSONObject jsonObject,
                           ParcelFileDescriptor parcelFileDescriptor) {
        MCTask gestureTask = MCTask.build()
                .usage(mLlmModel.getModel())
                .stream(false)
                .priority(MCPriority.MC_PRIORITY_HIGH)
                .param(jsonObject.toString());

        ModelCoreManager.getInstance().requestPfd(gestureTask, listener, parcelFileDescriptor);
    }

    protected JSONObject getJson(String modelName, boolean isRest, String prompt,
                                 boolean hasImage, boolean stream) throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("model", modelName);
        jsonObject.put("reset", isRest);
        jsonObject.put("stream", stream);
        JSONObject meta = new JSONObject();
        meta.put("image_id", mPicId);
        jsonObject.put("meta",  meta);
        JSONArray messages = getJsonArray(prompt, hasImage);
        jsonObject.put("messages", messages);
        return jsonObject;
    }

    @NonNull
    protected JSONArray getJsonArray(String prompt, boolean hasImage) throws JSONException {
        JSONArray messages = new JSONArray();
        JSONObject user = new JSONObject();
        user.put("role", "user");
        JSONArray content = new JSONArray();
        JSONObject text = new JSONObject();
        text.put("type", "text");
        text.put("text", prompt);
        content.put(text);
        if (hasImage) {
            JSONObject image = new JSONObject();
            image.put("type", "image");
            image.put("image_base64", "");
            content.put(image);
        }
        user.put("content", content);
        messages.put(user);
        return messages;
    }

    /**
     * 将字符串内容写入MemoryFile并返回FileDescriptor，可用于跨进程传递.
     * @param content 需要传递的字符串内容（如Base64图片字符串）
     * @param fileName 内存文件名（可随意指定）
     * @return FileDescriptor，失败返回null
     */
    protected ParcelFileDescriptor stringToMemoryFile(String content, String fileName) {
        if (content == null) return null;
        try {
            byte[] bytes = content.getBytes("UTF-8");
            MemoryFile memoryFile = new MemoryFile(fileName, bytes.length);
            memoryFile.writeBytes(bytes, 0, 0, bytes.length);
            Method method = MemoryFile.class.getDeclaredMethod("getFileDescriptor");
            FileDescriptor invoke = (FileDescriptor) method.invoke(memoryFile);
            return ParcelFileDescriptor.dup(invoke);
        } catch (Exception e) {
            Log.e(TAG, "stringToMemoryFile error", e);
            return null;
        }
    }

    protected void closeFd(ParcelFileDescriptor pfd) {
        if (pfd != null) {
            try {
                pfd.close();
            } catch (Exception e) {
                Log.e(TAG, "closeFd error", e);
            }
        }
    }

    /**
     * 设置请求限制，true表示限制请求，false表示不限制.
     * @param limit true表示限制请求，false表示不限制
     */
    public void setLimit(boolean limit) {
        Log.d(TAG, "setLimit " + limit);
        canRequest = limit;
    }

    /**
     * 请求完成，解除请求限制.
     */
    protected void reduceDone() {
        canRequest = true;
    }


    /**
     * 调用TTS服务.
     * @param intentType 意图类型
     * @param text 要合成的文本
     * @param asrId ASR ID
     * @param isFinished 是否是结束状态
     */
    protected void callTts(String intentType, String text, String asrId, boolean isFinished) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("action", "start");
            jsonObject.put("id", UUID.randomUUID().toString());
            jsonObject.put("content", text);
            jsonObject.put("isEnd", isFinished);

            ActionData actionData = new ActionData();
            actionData.setIntentType(intentType);
            actionData.setIntent("tts");
            actionData.setData(jsonObject.toString());
            ActionServiceManager.getInstance().handleAiIntent(
                    asrId,
                    SourceType.SOURCE_TYPE_LOCAL.getValue(),
                    actionData.toJsonStr()
            );
        } catch (Exception exception) {
            Log.e(TAG, "Generate json object failed: ", exception);
        }
    }

    /**
     * 启动ASR服务，zone=1代表主驾；timeout=0代表识别一次后结束.
     */
    protected void startAsr() {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("action", "start");
            jsonObject.put("id", UUID.randomUUID().toString());
            jsonObject.put("zone", ASR_ZONE_DRIVER);
            jsonObject.put("timeout", ASR_TIMEOUT_ONCE);

            ActionData actionData = new ActionData();
            actionData.setIntentType("vlm");
            actionData.setIntent("tts");
            actionData.setData(jsonObject.toString());
            String id = UUIDUtil.generateUUID();
            ActionServiceManager.getInstance().handleAiIntent(
                    id,
                    SourceType.SOURCE_TYPE_LOCAL.getValue(),
                    actionData.toJsonStr()
            );
        } catch (Exception exception) {
            Log.e(TAG, "Generate json object failed: ", exception);
        }
    }

    /**
     * 处理车控意图.
     * @param id ASR ID
     * @param sceneData 场景数据
     */
    protected void handleCarControlAiIntent(String id, String sceneData) {
        ActionData actionData = new ActionData();
        actionData.setIntentType(CAR_CONTROL);
        actionData.setIntent(CAR_CONTROL);
        actionData.setData(sceneData);
        Log.d(TAG, "convertPoiMessage: actionData = " + actionData.toJsonStr());
        ActionServiceManager.getInstance().handleAiIntent(
                id, SourceType.SOURCE_TYPE_LOCAL.getValue(), actionData.toJsonStr()
        );
    }


    /**
     * 启动车内氛围灯.
     */
    protected void startLight() {
        AcEvent acEvent = new AcEvent();
        acEvent.setTarget("ambientLightBrightness");
        String id = UUIDUtil.generateUUID();
        SceneCard sceneData = new SceneCard();
        sceneData.setIntent("");
        sceneData.setTts(new TtsData(id, "", true));
        sceneData.setEvent(acEvent);
        handleCarControlAiIntent(id, sceneData.toJsonStr());
    }


    /**
     * 关闭车内氛围灯.
     */
    protected void setLightColor(int color) {
        AcEvent acEvent = new AcEvent();
        acEvent.setTarget("ambientLightColor");
        acEvent.setValue(String.valueOf(color));
        String id = UUIDUtil.generateUUID();
        SceneCard sceneData = new SceneCard();
        sceneData.setIntent("");
        sceneData.setTts(new TtsData(id, "", true));
        sceneData.setEvent(acEvent);
        handleCarControlAiIntent(id, sceneData.toJsonStr());
    }





    /**
     * 根据颜色字符串获取对应的颜色值.
     * @param color 颜色字符串
     * @return 颜色值，未找到返回1
     */
    protected int getColorValue(String color) {
        if (TextUtils.isEmpty(color)) {
            Log.d(TAG, "getColorValue: color is empty");
            return 1;
        }
        Integer value = mColorMap.get(color.toLowerCase().trim());
        if (value == null) {
            Log.d(TAG, "getColorValue: color not found, color = " + color);
            for (String baseColor : mColorMap.keySet()) {
                if (baseColor.contains(color.toLowerCase().trim())
                        || color.toLowerCase().trim().contains(baseColor)) {
                    value = mColorMap.get(baseColor);
                    if (value != null) {
                        Log.d(TAG, "getColorValue: color = " + color
                                + ", baseColor = " + baseColor + ", value = " + value);
                        return value;
                    }
                }
            }
            return 1;
        }
        Log.d(TAG, "getColorValue: color = " + color + ", value = " + value);
        return value;
    }

    protected long getFaceId() {
        String eventData = PerceptionServiceManager.getInstance()
                .getEnvCacheStatusByName(EventName.MEMORY_DRIVER_SEAT_FACE_ID);
        if (!TextUtils.isEmpty(eventData)) {
            FaceEventBody faceEventBody = GsonUtil.stringToObject(eventData, FaceEventBody.class);
            if (faceEventBody != null) {
                return faceEventBody.getId();
            }
        }
        return 0L;
    }
}

/*
 * Copyright (c) 2018-2025 ThunderSoft
 * All Rights Reserved by Thunder Software Technology Co., Ltd and its affiliates.
 * You may not use, copy, distribute, modify, transmit in any form this file
 * except in compliance with ThunderSoft in writing by applicable law.
 */
package com.ts.auto.ai.incabinagent.service.condition;

import android.text.TextUtils;
import android.util.Log;

import com.ts.auto.ai.incabinagent.service.InCabinApplication;
import com.ts.auto.ai.incabinagent.service.bean.PropertyConfig;
import com.ts.auto.ai.incabinagent.service.manager.PropertyManager;
import com.ts.auto.ai.incabinagent.service.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class ConditionEvaluator {
    private static final String TAG = "ConditionEvaluator";
    public static final String TYPE_SYSTEM = "system";
    public static final String TYPE_PERCEPTION = "greet";
    public static final String TYPE_MODEL = "model";
    public static final String TYPE_ONLY_CHARACTERS = "onlyCharacters";
    public static final String TYPE_GESTURE = "gesture";
    public static final String TYPE_FUNCTION_CALL = "functionCall";
    public static final String TYPE_JSON = "isJson";

    public static final String TYPE_COMMAND = "CarControl";



    private volatile static ConditionEvaluator INSTANCE;

    public static ConditionEvaluator getInstance() {
        if (INSTANCE == null) {
            synchronized (ConditionEvaluator.class) {
                if (INSTANCE == null) {
                    INSTANCE = new ConditionEvaluator();
                }
            }
        }
        return INSTANCE;
    }

    public boolean evaluate(String type, String intent) {
        try {
            PropertyManager propertyManager
                    = PropertyManager.getInstance(InCabinApplication.getInstance());
            PropertyConfig.Condition condition = propertyManager.getCondition(type);
            LogUtil.d(TAG, "condition:" + condition
                    + " - mIntent:" + intent + " - mType:" + type);
            if (condition == null) {
                return decisionEvaluate(type, intent);
            }

            if (TextUtils.isEmpty(condition.getIntent())) {
                return true;
            }
            String method = condition.getMethod();

            switch (method) {
                case "contains":
                    return intent.contains(condition.getIntent())
                            || condition.getIntent().contains(intent);
                case "startsWith":
                    return intent.startsWith(condition.getIntent());
                case "endsWith":
                    return intent.endsWith(condition.getIntent());
                case "equals":
                    return intent.equals(condition.getIntent());
                default:
                    return true;
            }
        } catch (Exception exception) {
            Log.d(TAG, Log.getStackTraceString(exception));
        }
        return true;
    }

    public boolean decisionEvaluate(String type, String intent) {
        PropertyManager propertyManager
                = PropertyManager.getInstance(InCabinApplication.getInstance());
        PropertyConfig.Decision decision = propertyManager.getDecision(type);
        List<String> decisionList = decision.getExpectedValue();
        LogUtil.d(TAG, "condition:" + decision + " - mIntent:" + intent + " - mType:" + type);
        if (decisionList == null || decisionList.isEmpty()) {
            return true;
        }
        String method = decision.getMethod();
        switch (method) {
            case "greaterThan" :
                return ifHasGesture(intent, Float.parseFloat(decisionList.get(0)));
            case "contains":
                for (String expectedValue : decisionList) {
                    if (intent.contains(expectedValue)) {
                        return true;
                    }
                }
                return false;
            case "startsWith":
                for (String expectedValue : decisionList) {
                    if (intent.startsWith(expectedValue)) {
                        return true;
                    }
                }
                return false;
            case "endsWith":
                for (String expectedValue : decisionList) {
                    if (intent.endsWith(expectedValue)) {
                        return true;
                    }
                }
                return false;
            case "equals":
                for (String expectedValue : decisionList) {
                    if (intent.equals(expectedValue)) {
                        return true;
                    }
                }
                return false;
            case "isJson":
                if (TextUtils.isEmpty(intent)) {
                    return false;
                }
                try {
                    new JSONObject(intent);
                    return true;
                } catch (Exception e) {
                    LogUtil.e(TAG, "Invalid JSON format: " + e.getMessage());
                    return false;
                }
            default:
                LogUtil.e(TAG, "Unknown decision method: " + method);
                return true;
        }
    }

    private boolean ifHasGesture(String returnJson, float scoreMin) {
        try {
            JSONObject mainJson = new JSONObject(returnJson);
            JSONArray jsonArray = mainJson.getJSONArray("objects");
            int handSize = jsonArray.length();
            for (int i = 0; i < handSize; i++) {
                JSONObject jsonObject = (JSONObject) jsonArray.get(i);
                String status = jsonObject.getString("label");
                String score = jsonObject.getString("score");
                LogUtil.d(TAG, "score is:" + score);
                if (status.equals("hand") && (Float.parseFloat(score) > scoreMin)) {
                    return true;
                }
            }
        } catch (Exception ex) {
            LogUtil.e(TAG, "Error parsing gesture data: " + ex.getMessage());
        }
        return false;
    }
}

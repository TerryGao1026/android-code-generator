
package com.ts.auto.ai;

import android.content.Context;
import android.os.ParcelFileDescriptor;

import com.ts.auto.ai.incabinagent.service.utils.LogUtil;
import com.ts.auto.ai.modelcore.sdk.IMCClient;
import com.ts.auto.ai.modelcore.sdk.IMCInitListener;
import com.ts.auto.ai.modelcore.sdk.IMCRequestListener;
import com.ts.auto.ai.modelcore.sdk.MCClient;
import com.ts.auto.ai.modelcore.sdk.MCTask;

public class ModelCoreManager {
    private static final String TAG = "ModelCoreManager";

    private final IMCClient mClient;
    private volatile static ModelCoreManager INSTANCE;
    private boolean isInitialized = false;

    public static ModelCoreManager getInstance() {
        if (INSTANCE == null) {
            synchronized (ModelCoreManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new ModelCoreManager();
                }
            }
        }
        return INSTANCE;
    }

    private ModelCoreManager() {
        mClient = MCClient.getInstance();
    }

    public void init(Context context) {
        if (context == null) {
            LogUtil.e(TAG, "init failed: context is null");
            return;
        }
        Context appContext = context.getApplicationContext();
        mClient.init(appContext, new IMCInitListener() {
            @Override
            public void onInit(boolean success) {
                LogUtil.i(TAG, "onInit isSuccess: " + success);
                isInitialized = success;
            }
        });
    }

    public void unInit() {
        LogUtil.i(TAG, "unInit");
        if (!isInitialized) {
            LogUtil.w(TAG, "unInit: service was not initialized");
            return;
        }
        isInitialized = false;
        mClient.unInit();
    }

    /**
     * Request a task to the Model Core service.
     *
     * @param task The MCTask to be executed.
     * @param subscriber The listener to receive the request result.
     */
    public void request(MCTask task, IMCRequestListener subscriber) {
        if (!isInitialized) {
            LogUtil.e(TAG, "request failed: service not initialized");
            if (subscriber != null) {
                subscriber.onFailure("service not initialized");
            }
            return;
        }
        if (task == null) {
            LogUtil.e(TAG, "request failed: task is null");
            if (subscriber != null) {
                subscriber.onFailure("task is null");
            }
            return;
        }
        if (subscriber == null) {
            LogUtil.e(TAG, "request failed: subscriber is null");
            return;
        }
        LogUtil.d(TAG, "sending request: " + task.getUsage());
        mClient.request(task, subscriber);
    }

    /**
     * Request a ParcelFileDescriptor for the given task.
     *
     * @param task The MCTask to be executed.
     * @param subscriber The listener to receive the request result.
     * @param parcelFileDescriptor The ParcelFileDescriptor to be used for the request.
     */
    public void requestPfd(MCTask task, IMCRequestListener subscriber,
                           ParcelFileDescriptor parcelFileDescriptor) {
        if (!isInitialized) {
            LogUtil.e(TAG, "request failed: service not initialized");
            if (subscriber != null) {
                subscriber.onFailure("service not initialized");
            }
            return;
        }
        if (task == null) {
            LogUtil.e(TAG, "request failed: task is null");
            if (subscriber != null) {
                subscriber.onFailure("task is null");
            }
            return;
        }
        if (subscriber == null) {
            LogUtil.e(TAG, "request failed: subscriber is null");
            return;
        }
        LogUtil.d(TAG, "sending request: " + task.getUsage());
        mClient.request(task, parcelFileDescriptor,subscriber);
    }


}

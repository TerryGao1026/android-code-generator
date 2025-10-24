
package com.ts.auto.ai;

import static com.ts.auto.ai.perception.sdk.IVisionPerceptionListener.Stub;
import static com.ts.auto.ai.perception.sdk.constants.Constants.MEDIA_SOURCE_CAMERA2;
import static com.ts.auto.ai.perception.sdk.constants.Constants.VISION_SCENE_IN_CAR;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.util.Log;
import android.view.Surface;

import com.ts.auto.ai.incabinagent.service.bean.AsrBean;
import com.ts.auto.ai.incabinagent.service.bean.FaceEventBody;
import com.ts.auto.ai.incabinagent.service.bean.OmsBean;
import com.ts.auto.ai.incabinagent.service.condition.ConditionEvaluator;
import com.ts.auto.ai.incabinagent.service.control.CommandControl;
import com.ts.auto.ai.incabinagent.service.control.GreetControl;
import com.ts.auto.ai.incabinagent.service.control.InCabinControl;
import com.ts.auto.ai.incabinagent.service.control.QaControl;
import com.ts.auto.ai.incabinagent.service.utils.GsonUtil;
import com.ts.auto.ai.incabinagent.service.utils.LogUtil;
import com.ts.auto.ai.perception.sdk.IEnvPerceptionListener;
import com.ts.auto.ai.perception.sdk.IVisionPerceptionListener;
import com.ts.auto.ai.perception.sdk.PerceptionManager;
import com.ts.auto.ai.perception.sdk.PerceptionManagerInterface.ServiceConnectionListener;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class PerceptionServiceManager {
    private static final String TAG = "CusPerceptionManager";
    private static final int BUFFER_SIZE = 4096;
    private static final int INIT_CAMERA_DELAY = 1000; // 初始化相机延迟时间
    public static final int VISION_TYPE_CABIN = 4; // 舱内类型
    private final PerceptionManager mPerceptionManager;
    private volatile static PerceptionServiceManager INSTANCE;
    private volatile boolean mIsServiceConnected = false;
    private static int FRAME_RETRY_DELAY_MS; // 获取视频帧重试延迟
    private final Handler mHandler;
    private Surface mSurface;
    private SurfaceTexture mSurfaceTexture;
    private List<String> mEnvList;
    private final Runnable mRetryRunnable = new Runnable() {
        @Override
        public void run() {
            LogUtil.d(TAG, "retry obtain video frame after " + FRAME_RETRY_DELAY_MS + "ms");
            tryGetCapturePicture();
        }
    };

    private final ServiceConnectionListener mConnectionListener = new ServiceConnectionListener() {
        @Override
        public void onServiceConnected() {
            Log.d(TAG, "PerceptionManager connected");
            mIsServiceConnected = true;
            mPerceptionManager.addEnvPerceptionListener(mEnvList, mEnvListener);
            mHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    InCabinControl.getInstance().startCamera();
                }
            }, INIT_CAMERA_DELAY);
        }

        @Override
        public void onServiceDisconnected() {
            Log.d(TAG, "PerceptionManager disconnected");
            mIsServiceConnected = false;
        }
    };

    private final IEnvPerceptionListener mEnvListener = new IEnvPerceptionListener.Stub() {
        @Override
        public void onEventStatusChanged(String eventName, String data, int zone) {
            Log.d(TAG, "onEventStatusChanged eventName: "
                    + eventName + ", data: " + data + ", zone: " + zone);
            if (eventName.equals("human.asr")) {
                AsrBean asrBean = GsonUtil.stringToObject(data, AsrBean.class);
                QaControl.getInstance().setAsr(asrBean.getAsr());
            }
            if (ConditionEvaluator.getInstance()
                    .evaluate(ConditionEvaluator.TYPE_PERCEPTION, eventName)) {
                FaceEventBody faceEventBody = GsonUtil.stringToObject(data, FaceEventBody.class);
                GreetControl.getInstance().setLimit(faceEventBody);
            }

            if (ConditionEvaluator
                    .getInstance()
                    .evaluate(ConditionEvaluator.TYPE_GESTURE, eventName)) {
                OmsBean omsBean = GsonUtil.stringToObject(data, OmsBean.class);
                CommandControl.getInstance().requestCommand(omsBean.getGestureRecognitionStatus());
            }
        }
    };

    private final Stub mVisionPerceptionListener = new Stub() {
        @Override
        public void onCaptureResult(String path) throws RemoteException {
            LogUtil.d(TAG, "onCaptureResult path: " + path);
            if (mPerceptionCallback != null) {
                mPerceptionCallback.onCaptureResult(path);
            }
        }

        @Override
        public void onVideoFileResult(String path) throws RemoteException {
            LogUtil.d(TAG, "onVideoFileResult path: " + path);
        }

        @Override
        public void onMemoryFileResult(ParcelFileDescriptor descriptor,
                                       String id) throws RemoteException {
            if (mPerceptionCallback != null) {
                String base64Data = readStringFromParcelFileDescriptor(descriptor);
                mPerceptionManager.releaseFd(id);
                mPerceptionCallback.onMemoryFileResult(base64Data, id);
            }
        }

        @Override
        public void onDetectFileResult(String id, String type) throws RemoteException {
            LogUtil.d(TAG, "onDetectFileResult id: " + id);
        }

        @Override
        public void onCropFileResult(ParcelFileDescriptor descriptor,
                                     long id) throws RemoteException {
            LogUtil.d(TAG, "onCropFileResult id: " + id);
        }

    };


    /**
     * 从 ParcelFileDescriptor 中读取字符串数据.
     *
     * @param pfd ParcelFileDescriptor 对象
     * @return 读取的字符串数据，如果读取失败则返回错误信息
     */
    public String readStringFromParcelFileDescriptor(ParcelFileDescriptor pfd) {
        if (pfd == null) {
            return "";
        }
        try (FileInputStream fis = new FileInputStream(pfd.getFileDescriptor());
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int len;
            while ((len = fis.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            LogUtil.e(TAG, "读取数据失败: " + exception.getMessage());
            return "读取数据失败: ";
        }
    }

    public interface PerceptionCallback {
        void onCaptureResult(String path);

        void onVideoFileResult(String path);

        void onMemoryFileResult(String base64, String id);
    }

    public static PerceptionServiceManager getInstance() {
        if (INSTANCE == null) {
            synchronized (PerceptionServiceManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new PerceptionServiceManager();
                }
            }
        }
        return INSTANCE;
    }

    private PerceptionServiceManager() {
        mPerceptionManager = PerceptionManager.getInstance();
        mHandler = new Handler(Looper.getMainLooper());

    }

    public void init(Context context) {
        if (context == null) {
            LogUtil.e(TAG, "init failed: context is null");
            return;
        }
        Context appContext = context.getApplicationContext();
        PropertyManager propertyManager = PropertyManager.getInstance(appContext);
        mEnvList = propertyManager.getEnvList();
        FRAME_RETRY_DELAY_MS = propertyManager.getFrameRetryDelayMs();
        mPerceptionManager.init(appContext, PerceptionManager.INVALID_USERID);
        mPerceptionManager.addConnectionListener(mConnectionListener);
    }

    public void unInit() {
        LogUtil.i(TAG, "unInit");
        mPerceptionManager.removeConnectionListener(mConnectionListener);
        mIsServiceConnected = false;
    }

    public void startVideoStream() {
        LogUtil.i(TAG, "startVideoStream");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "startVideoStream: service not connected");
            return;
        }
        mPerceptionManager.setVisionMediaSource(MEDIA_SOURCE_CAMERA2, 1);
    }

    public void setVisionDisplaySurface(Surface surface) {
        LogUtil.i(TAG, "setVisionDisplaySurface");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "setVisionDisplaySurface: service not connected");
            return;
        }
        //mPerceptionManager.setVisionDisplaySurface(surface, 1);
    }

    /**
     * 开启图片识别，获取识别坐标.
     *
     * @param listener 回调监听器
     * @param type     视觉类型
     * @param cameraId 摄像头ID
     */
    public void getCoordinate(IVisionPerceptionListener listener, int type, int cameraId) {
        LogUtil.i(TAG, "getCoordinate");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "getCoordinate: service not connected");
            return;
        }
        if (listener == null) {
            LogUtil.e(TAG, "getCoordinate failed: listener is null");
            return;
        }
        mPerceptionManager.getCoordinate(listener, type, cameraId);
    }

    /**
     * 获取裁剪图片.
     *
     * @param id    图片id
     * @param listener     回调监听器
     * @param targetWidth  目标宽度
     * @param targetHeight 目标高度
     */
    public void getCroppedPicture(String id,
                                  IVisionPerceptionListener listener,
                                  int targetWidth,
                                  int targetHeight) {
        LogUtil.i(TAG, "getCroppedPicture");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "getCroppedPicture: service not connected");
            return;
        }
        if (listener == null) {
            LogUtil.e(TAG, "getCroppedPicture failed: listener is null");
            return;
        }
        mPerceptionManager.getCroppedPicture(id, listener, targetWidth, targetHeight);
    }

    /**
     * 获取抓拍图片.
     *
     * @param timestamp   时间戳
     * @param listener    回调监听器
     * @param visionScene 视觉场景
     */
    public void getCapturePicture(String timestamp,
                                  IVisionPerceptionListener listener,
                                  int visionScene) {
        LogUtil.i(TAG, "getCapturePicture");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "getCapturePicture: service not connected");
            return;
        }
        if (listener == null) {
            LogUtil.e(TAG, "getCapturePicture failed: listener is null");
            return;
        }
        mPerceptionManager.getCapturePicture(timestamp, listener, visionScene, 1);
    }

    /**
     * 获取抓拍图片文件路径.
     *
     * @param timestamp 时间戳
     * @param listener  回调监听器
     */
    public void getCapturePictureFile(String timestamp,
                                      IVisionPerceptionListener listener) {

        LogUtil.i(TAG, "getCapturePictureFile");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "getCapturePictureFile: service not connected");
            return;
        }
        if (listener == null) {
            LogUtil.e(TAG, "getCapturePictureFile failed: listener is null");
            return;
        }

        mPerceptionManager.getCapturePictureFile(timestamp, listener);
    }

    /**
     * 释放相机资源.
     */

    public void releaseCamera() {
        LogUtil.i(TAG, "releaseCamera");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "releaseCamera: service not connected");
            return;
        }
        //mPerceptionManager.releaseCamera(1);
    }

    /**
     * 根据环境感知名称获取缓存状态.
     *
     * @param locationInfo 环境感知名称
     * @return 缓存状态字符串
     */
    public String getEnvCacheStatusByName(String locationInfo) {
        LogUtil.i(TAG, "getEnvCacheStatusByName");
        if (!mIsServiceConnected) {
            LogUtil.e(TAG, "getEnvCacheStatusByName: service not connected");
            return "";
        }

        return mPerceptionManager.getEnvCacheStatusByName(locationInfo);
    }

    private PerceptionCallback mPerceptionCallback;

    public void startCamera(int width, int height, PerceptionCallback perceptionCallback) {
        mPerceptionCallback = perceptionCallback;
        mSurfaceTexture = new SurfaceTexture(0);
        mSurfaceTexture.setDefaultBufferSize(width, height); // 设置一个合理的缓冲区大小
        mSurface = new Surface(mSurfaceTexture);
        setVisionDisplaySurface(mSurface);
        startVideoStream();
        captureVideoFrame();
    }

    private void captureVideoFrame() {
        tryGetCapturePicture();
    }

    private void tryGetCapturePicture() {
        // 生成时间戳
        String timestamp = String.valueOf(System.currentTimeMillis());
        try {
            getCapturePicture(timestamp, mVisionPerceptionListener, VISION_SCENE_IN_CAR);
        } catch (Exception e) {
            LogUtil.e(TAG, "getCapturePicture failed: " + e.getMessage());
            // 即使发生异常，也继续重试流程
        }
        mHandler.postDelayed(mRetryRunnable, FRAME_RETRY_DELAY_MS);
    }


    /**
     * 释放资源.
     */
    public void releaseResources() {
        LogUtil.d(TAG, "releaseResources");
        // 释放相机资源
        PerceptionServiceManager.getInstance().releaseCamera();

        // 释放 Surface 资源
        if (mSurface != null) {
            mSurface.release();
            mSurface = null;
        }

        if (mSurfaceTexture != null) {
            mSurfaceTexture.release();
            mSurfaceTexture = null;
        }

        // 取消所有延迟任务
        mHandler.removeCallbacksAndMessages(null);

    }
}

package com.localpro.localproandroid.api;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.localpro.localproandroid.utils.SessionManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // 10.0.2.2 = Android Emulator's alias for host machine localhost
    // 192.168.8.171 = Host machine LAN IP for physical device on same WiFi
    private static final String EMULATOR_URL = "http://10.0.2.2:5000/";
    private static final String DEVICE_URL = "http://192.168.8.171:5000/";

    private static Context appContext;
    private static Retrofit retrofit = null;
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public static void init(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
    }

    private static String getBaseUrl() {
        // Detect if running inside the Android emulator
        boolean isEmulator = Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT);
        return isEmulator ? EMULATOR_URL : DEVICE_URL;
    }

    public static synchronized ApiService getApiService() {
        if (retrofit == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new UnauthorizedInterceptor())
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(getBaseUrl())
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(ApiService.class);
    }

    private static final class UnauthorizedInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            Response response = chain.proceed(request);

            if (response.code() != 401 || appContext == null) {
                return response;
            }

            String authHeader = request.header("Authorization");
            boolean hadBearerAuth = authHeader != null && authHeader.startsWith("Bearer ");
            boolean hasSavedToken = SessionManager.hasAuthToken(appContext);
            String path = request.url().encodedPath();

            if (!SessionManager.shouldHandleUnauthorized(path, hadBearerAuth, hasSavedToken)) {
                return response;
            }

            if (SessionManager.tryAcquireUnauthorizedGuard()) {
                String userId = SessionManager.getUserId(appContext);
                String bodyPreview = readBodyPreview(response);
                if (SessionManager.isAccountDeletedError(bodyPreview)) {
                    SessionManager.clearSessionAndUserDraft(appContext, userId);
                } else {
                    SessionManager.clearSession(appContext);
                }

                final Context ctx = appContext;
                MAIN_HANDLER.post(() -> {
                    Toast.makeText(ctx, SessionManager.MESSAGE_SESSION_EXPIRED, Toast.LENGTH_LONG).show();
                    SessionManager.navigateToLogin(ctx);
                });
            }

            return response;
        }

        private String readBodyPreview(Response response) {
            try {
                ResponseBody peek = response.peekBody(4096);
                return new String(peek.bytes(), StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                return "";
            }
        }
    }
}

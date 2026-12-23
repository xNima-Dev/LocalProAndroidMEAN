package com.localpro.localproandroid.views;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewParent;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.Nullable;

import com.localpro.localproandroid.utils.SriLankaMapLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Custom Canvas/Path vector map of Sri Lanka's 25 districts with:
 * - Zero allocations during onDraw (cached paths, pre-allocated Paint/Matrix objects)
 * - Ray-casting point-in-polygon tap detection + tiny-district edge snapping
 * - Smooth spring-like zoom/pan animation, 3D-like district lift + shadow, and non-focus dimming
 * - Zoom-aware district labels + pinch-to-zoom and drag panning
 */
public class SriLankaDistrictMapView extends View {

    public interface OnDistrictTapListener {
        void onDistrictTapped(String districtName);
    }

    public interface OnZoomStateChangedListener {
        void onZoomStateChanged(boolean isZoomedOrFocused);
    }

    private static final float MIN_USER_SCALE = 1.0f;
    private static final float MAX_USER_SCALE = 6.0f;
    private static final float TOUCH_SNAP_DP = 20f;
    private static final float LIFT_OFFSET_DP = 5f;
    private static final float SHADOW_OFFSET_X_DP = 3f;
    private static final float SHADOW_OFFSET_Y_DP = 7f;
    private static final long ZOOM_ANIM_MS = 340L;

    private static final class CachedDistrict {
        final SriLankaMapLoader.DistrictFeature feature;
        final Path basePath = new Path();
        final Path screenPath = new Path();
        final Path shadowPath = new Path();

        CachedDistrict(SriLankaMapLoader.DistrictFeature feature) {
            this.feature = feature;
            this.basePath.setFillType(Path.FillType.EVEN_ODD);
            for (float[] ring : feature.polygons) {
                if (ring.length < 6) continue;
                basePath.moveTo(ring[0], ring[1]);
                for (int i = 2; i < ring.length; i += 2) {
                    basePath.lineTo(ring[i], ring[i + 1]);
                }
                basePath.close();
            }
        }
    }

    private final List<CachedDistrict> cachedDistricts = new ArrayList<>();
    private final Set<String> selectedDistrictNames = new HashSet<>();
    @Nullable
    private String focusedDistrictName;

    private SriLankaMapLoader.MapData mapData;
    private OnDistrictTapListener onDistrictTapListener;
    private OnZoomStateChangedListener onZoomStateChangedListener;

    // Pre-allocated drawing tools (no allocations inside onDraw)
    private final Matrix drawMatrix = new Matrix();
    private final Matrix liftMatrix = new Matrix();
    private final Matrix shadowMatrix = new Matrix();
    private final Matrix inverseMatrix = new Matrix();
    private final float[] pointScratch = new float[2];

    private final Paint fillUnselectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillSelectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillFocusedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeUnselectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeSelectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeFocusedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float baseScale = 1f;
    private float baseOffsetX = 0f;
    private float baseOffsetY = 0f;

    private float userScale = 1f;
    private float panX = 0f;
    private float panY = 0f;
    private float liftProgress = 0f;

    private final float density;
    private final float snapTouchPx;
    private final float liftOffsetPx;
    private final float shadowDxPx;
    private final float shadowDyPx;
    private final float labelTextSizePx;
    private final float minLabelHeightPx;

    private final ScaleGestureDetector scaleGestureDetector;
    private final GestureDetector gestureDetector;
    private ValueAnimator cameraAnimator;
    private boolean isDraggingOrPinching = false;

    public SriLankaDistrictMapView(Context context) {
        this(context, null);
    }

    public SriLankaDistrictMapView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SriLankaDistrictMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        snapTouchPx = TOUCH_SNAP_DP * density;
        liftOffsetPx = LIFT_OFFSET_DP * density;
        shadowDxPx = SHADOW_OFFSET_X_DP * density;
        shadowDyPx = SHADOW_OFFSET_Y_DP * density;
        labelTextSizePx = 10.5f * scaledDensity;
        minLabelHeightPx = 15f * density;

        initPaints();
        setClickable(true);
        setFocusable(true);

        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());

        mapData = SriLankaMapLoader.loadFromAssets(context);
        if (mapData != null) {
            for (SriLankaMapLoader.DistrictFeature feature : mapData.districts) {
                cachedDistricts.add(new CachedDistrict(feature));
            }
        }
        updateAccessibilityDescription();
    }

    private void initPaints() {
        fillUnselectedPaint.setStyle(Paint.Style.FILL);
        fillUnselectedPaint.setColor(Color.parseColor("#1E293B"));

        fillSelectedPaint.setStyle(Paint.Style.FILL);
        fillSelectedPaint.setColor(Color.parseColor("#124866"));

        fillFocusedPaint.setStyle(Paint.Style.FILL);
        fillFocusedPaint.setColor(Color.parseColor("#0E5E82"));

        shadowPaint.setStyle(Paint.Style.FILL);
        shadowPaint.setColor(Color.argb(190, 2, 6, 23));

        glowStrokePaint.setStyle(Paint.Style.STROKE);
        glowStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        glowStrokePaint.setStrokeWidth(5f * density);
        glowStrokePaint.setColor(Color.argb(95, 0, 210, 255));

        strokeUnselectedPaint.setStyle(Paint.Style.STROKE);
        strokeUnselectedPaint.setStrokeJoin(Paint.Join.ROUND);
        strokeUnselectedPaint.setStrokeWidth(1.0f * density);
        strokeUnselectedPaint.setColor(Color.parseColor("#475569"));

        strokeSelectedPaint.setStyle(Paint.Style.STROKE);
        strokeSelectedPaint.setStrokeJoin(Paint.Join.ROUND);
        strokeSelectedPaint.setStrokeWidth(1.7f * density);
        strokeSelectedPaint.setColor(Color.parseColor("#00D2FF"));

        strokeFocusedPaint.setStyle(Paint.Style.STROKE);
        strokeFocusedPaint.setStrokeJoin(Paint.Join.ROUND);
        strokeFocusedPaint.setStrokeWidth(2.4f * density);
        strokeFocusedPaint.setColor(Color.parseColor("#38E8FF"));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(labelTextSizePx);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelPaint.setColor(Color.parseColor("#E2E8F0"));

        labelShadowPaint.setTextAlign(Paint.Align.CENTER);
        labelShadowPaint.setTextSize(labelTextSizePx);
        labelShadowPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelShadowPaint.setColor(Color.argb(215, 2, 6, 23));
    }

    public void setOnDistrictTapListener(@Nullable OnDistrictTapListener listener) {
        this.onDistrictTapListener = listener;
    }

    public void setOnZoomStateChangedListener(@Nullable OnZoomStateChangedListener listener) {
        this.onZoomStateChangedListener = listener;
    }

    public void setSelectedDistricts(@Nullable List<String> districts) {
        selectedDistrictNames.clear();
        if (districts != null) {
            for (String d : districts) {
                if (d != null && !d.trim().isEmpty()) {
                    selectedDistrictNames.add(d.trim());
                }
            }
        }
        updateAccessibilityDescription();
        invalidate();
    }

    public void clearFocusHighlight(boolean alsoResetZoom) {
        if (alsoResetZoom) {
            resetZoom();
            return;
        }
        focusedDistrictName = null;
        if (liftProgress > 0f) {
            ValueAnimator settle = ValueAnimator.ofFloat(liftProgress, 0f);
            settle.setDuration(200L);
            settle.addUpdateListener(anim -> {
                liftProgress = (float) anim.getAnimatedValue();
                invalidate();
            });
            settle.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    notifyZoomState();
                }
            });
            settle.start();
        } else {
            notifyZoomState();
            invalidate();
        }
    }

    public void focusAndZoomToDistrict(String districtName) {
        if (mapData == null || districtName == null) return;
        SriLankaMapLoader.DistrictFeature feature = mapData.findByName(districtName);
        if (feature == null || getWidth() <= 0 || getHeight() <= 0) return;

        focusedDistrictName = feature.name;

        float pad = 20f * density;
        float availW = Math.max(1f, getWidth() - 2f * pad);
        float availH = Math.max(1f, getHeight() - 2f * pad);
        float distW = Math.max(20f, feature.maxX - feature.minX);
        float distH = Math.max(20f, feature.maxY - feature.minY);

        float desiredTotalScale = Math.min((availW * 0.52f) / distW, (availH * 0.52f) / distH);
        float targetScale = Math.max(1.9f, Math.min(4.6f, desiredTotalScale / Math.max(0.001f, baseScale)));

        float cxMap = (feature.minX + feature.maxX) * 0.5f;
        float cyMap = (feature.minY + feature.maxY) * 0.5f;

        float viewCx = getWidth() * 0.5f;
        float viewCy = getHeight() * 0.48f;
        float targetTotalScale = baseScale * targetScale;

        float targetPanX = viewCx - (baseOffsetX * targetScale + cxMap * targetTotalScale);
        float targetPanY = viewCy - (baseOffsetY * targetScale + cyMap * targetTotalScale);

        animateCamera(targetScale, targetPanX, targetPanY, 1f);
    }

    public void resetZoom() {
        focusedDistrictName = null;
        animateCamera(MIN_USER_SCALE, 0f, 0f, 0f);
    }

    private void animateCamera(float endScale, float endPanX, float endPanY, float endLift) {
        if (cameraAnimator != null) {
            cameraAnimator.cancel();
        }
        final float startScale = userScale;
        final float startPanX = panX;
        final float startPanY = panY;
        final float startLift = liftProgress;

        cameraAnimator = ValueAnimator.ofFloat(0f, 1f);
        cameraAnimator.setDuration(ZOOM_ANIM_MS);
        cameraAnimator.setInterpolator(new OvershootInterpolator(0.45f));
        cameraAnimator.addUpdateListener(anim -> {
            float t = (float) anim.getAnimatedValue();
            userScale = Math.max(MIN_USER_SCALE, Math.min(MAX_USER_SCALE,
                    startScale + (endScale - startScale) * t));
            panX = startPanX + (endPanX - startPanX) * t;
            panY = startPanY + (endPanY - startPanY) * t;
            liftProgress = Math.max(0f, Math.min(1f, startLift + (endLift - startLift) * t));
            clampPan();
            rebuildDrawMatrix();
            invalidate();
        });
        cameraAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                notifyZoomState();
            }
        });
        cameraAnimator.start();
        notifyZoomState();
    }

    private void notifyZoomState() {
        if (onZoomStateChangedListener != null) {
            boolean active = userScale > 1.05f || focusedDistrictName != null;
            onZoomStateChangedListener.onZoomStateChanged(active);
        }
    }

    private void updateAccessibilityDescription() {
        if (selectedDistrictNames.isEmpty()) {
            setContentDescription("Interactive map of Sri Lanka 25 districts. No districts selected. Tap a district or use Choose from list.");
        } else {
            List<String> sorted = new ArrayList<>(selectedDistrictNames);
            Collections.sort(sorted);
            setContentDescription("Interactive map of Sri Lanka districts. Selected: " + TextUtils.join(", ", sorted));
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (mapData == null || w <= 0 || h <= 0) return;

        float pad = 16f * density;
        float availW = Math.max(1f, w - 2f * pad);
        float availH = Math.max(1f, h - 2f * pad);

        baseScale = Math.min(availW / mapData.width, availH / mapData.height);
        baseOffsetX = (w - mapData.width * baseScale) * 0.5f;
        baseOffsetY = (h - mapData.height * baseScale) * 0.5f;

        clampPan();
        rebuildDrawMatrix();
    }

    private void clampPan() {
        if (mapData == null || getWidth() <= 0 || getHeight() <= 0) return;
        float totalScale = baseScale * userScale;
        float mapW = mapData.width * totalScale;
        float mapH = mapData.height * totalScale;

        float marginX = getWidth() * 0.25f;
        float marginY = getHeight() * 0.25f;

        float leftAtZero = baseOffsetX * userScale;
        float topAtZero = baseOffsetY * userScale;

        float minPanX = (getWidth() - marginX) - (leftAtZero + mapW);
        float maxPanX = marginX - leftAtZero;
        float minPanY = (getHeight() - marginY) - (topAtZero + mapH);
        float maxPanY = marginY - topAtZero;

        if (minPanX > maxPanX) {
            float mid = (minPanX + maxPanX) * 0.5f;
            minPanX = mid;
            maxPanX = mid;
        }
        if (minPanY > maxPanY) {
            float mid = (minPanY + maxPanY) * 0.5f;
            minPanY = mid;
            maxPanY = mid;
        }

        panX = Math.max(minPanX, Math.min(maxPanX, panX));
        panY = Math.max(minPanY, Math.min(maxPanY, panY));
    }

    private void rebuildDrawMatrix() {
        float totalScale = baseScale * userScale;
        drawMatrix.reset();
        drawMatrix.postScale(totalScale, totalScale);
        drawMatrix.postTranslate(baseOffsetX * userScale + panX, baseOffsetY * userScale + panY);
        drawMatrix.invert(inverseMatrix);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mapData == null || cachedDistricts.isEmpty()) return;

        float totalScale = baseScale * userScale;
        int normalDimAlpha = Math.round(255f * (1f - 0.58f * liftProgress));
        fillUnselectedPaint.setAlpha(normalDimAlpha);
        strokeUnselectedPaint.setAlpha(normalDimAlpha);
        fillSelectedPaint.setAlpha(normalDimAlpha);
        strokeSelectedPaint.setAlpha(normalDimAlpha);

        CachedDistrict focusedEntry = null;

        // Pass 1: Non-focused districts (selected highlighted in cyan, unselected in slate)
        for (int i = 0; i < cachedDistricts.size(); i++) {
            CachedDistrict entry = cachedDistricts.get(i);
            if (focusedDistrictName != null && focusedDistrictName.equals(entry.feature.name)) {
                focusedEntry = entry;
                continue;
            }
            entry.basePath.transform(drawMatrix, entry.screenPath);
            boolean isSelected = selectedDistrictNames.contains(entry.feature.name);
            canvas.drawPath(entry.screenPath, isSelected ? fillSelectedPaint : fillUnselectedPaint);
            canvas.drawPath(entry.screenPath, isSelected ? strokeSelectedPaint : strokeUnselectedPaint);
        }

        // Pass 2: Focused district with 3D-like lift, shadow, and cyan glow
        if (focusedEntry != null) {
            float liftY = -liftOffsetPx * liftProgress;
            float shX = shadowDxPx * liftProgress;
            float shY = shadowDyPx * liftProgress;

            shadowMatrix.set(drawMatrix);
            shadowMatrix.postTranslate(shX, shY);
            focusedEntry.basePath.transform(shadowMatrix, focusedEntry.shadowPath);
            canvas.drawPath(focusedEntry.shadowPath, shadowPaint);

            liftMatrix.set(drawMatrix);
            liftMatrix.postTranslate(0f, liftY);
            focusedEntry.basePath.transform(liftMatrix, focusedEntry.screenPath);
            canvas.drawPath(focusedEntry.screenPath, fillFocusedPaint);
            canvas.drawPath(focusedEntry.screenPath, glowStrokePaint);
            canvas.drawPath(focusedEntry.screenPath, strokeFocusedPaint);
        }

        // Pass 3: Smart zoom-aware labels (hidden for tiny districts until zoomed in)
        for (int i = 0; i < cachedDistricts.size(); i++) {
            CachedDistrict entry = cachedDistricts.get(i);
            SriLankaMapLoader.DistrictFeature f = entry.feature;
            boolean isFocused = focusedDistrictName != null && focusedDistrictName.equals(f.name);
            boolean isSelected = selectedDistrictNames.contains(f.name);

            float screenW = (f.maxX - f.minX) * totalScale;
            float screenH = (f.maxY - f.minY) * totalScale;
            float approxTextW = labelPaint.measureText(f.name);

            boolean fitsNaturally = screenW >= approxTextW * 0.78f && screenH >= minLabelHeightPx;
            if (!fitsNaturally && !isFocused) {
                continue;
            }

            pointScratch[0] = f.labelX;
            pointScratch[1] = f.labelY;
            drawMatrix.mapPoints(pointScratch);
            float sx = pointScratch[0];
            float sy = pointScratch[1] + labelTextSizePx * 0.35f;
            if (isFocused) {
                sy -= liftOffsetPx * liftProgress;
            }

            int textAlpha;
            if (isFocused) {
                textAlpha = 255;
            } else if (focusedDistrictName != null && liftProgress > 0.05f) {
                textAlpha = Math.round(255f * (1f - 0.55f * liftProgress));
            } else {
                // Smooth fade-in as tiny districts become large enough on zoom
                float fitRatio = Math.min(screenW / Math.max(1f, approxTextW * 0.78f),
                        screenH / Math.max(1f, minLabelHeightPx));
                float fade = Math.max(0f, Math.min(1f, (fitRatio - 1f) * 3.5f + 0.65f));
                textAlpha = Math.round(255f * fade);
            }

            labelShadowPaint.setAlpha(Math.min(215, textAlpha));
            labelPaint.setAlpha(textAlpha);
            labelPaint.setColor(isFocused || isSelected
                    ? Color.parseColor("#FFFFFF")
                    : Color.parseColor("#CBD5E1"));

            canvas.drawText(f.name, sx + 1f * density, sy + 1f * density, labelShadowPaint);
            canvas.drawText(f.name, sx, sy, labelPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        ViewParent parent = getParent();
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (parent != null) {
                parent.requestDisallowInterceptTouchEvent(true);
            }
            if (cameraAnimator != null && cameraAnimator.isRunning()) {
                cameraAnimator.cancel();
            }
            isDraggingOrPinching = false;
        }

        boolean handledScale = scaleGestureDetector.onTouchEvent(event);
        boolean handledGesture = gestureDetector.onTouchEvent(event);

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (parent != null) {
                parent.requestDisallowInterceptTouchEvent(false);
            }
        }

        return handledScale || handledGesture || super.onTouchEvent(event);
    }

    private final class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScaleBegin(ScaleGestureDetector detector) {
            isDraggingOrPinching = true;
            return true;
        }

        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            if (mapData == null) return false;
            float factor = detector.getScaleFactor();
            float prevScale = userScale;
            float newScale = Math.max(MIN_USER_SCALE, Math.min(MAX_USER_SCALE, prevScale * factor));
            if (newScale != prevScale) {
                float ratio = newScale / prevScale;
                float fx = detector.getFocusX();
                float fy = detector.getFocusY();
                // Keep focal point anchored under fingers
                panX = fx - (fx - (baseOffsetX * prevScale + panX)) * ratio - baseOffsetX * newScale;
                panY = fy - (fy - (baseOffsetY * prevScale + panY)) * ratio - baseOffsetY * newScale;
                userScale = newScale;
                clampPan();
                rebuildDrawMatrix();
                notifyZoomState();
                invalidate();
            }
            return true;
        }
    }

    private final class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(MotionEvent e) {
            return true;
        }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            if (scaleGestureDetector.isInProgress()) {
                return false;
            }
            isDraggingOrPinching = true;
            panX -= distanceX;
            panY -= distanceY;
            clampPan();
            rebuildDrawMatrix();
            invalidate();
            return true;
        }

        @Override
        public boolean onSingleTapConfirmed(MotionEvent e) {
            if (mapData == null || isDraggingOrPinching) {
                return false;
            }
            pointScratch[0] = e.getX();
            pointScratch[1] = e.getY();
            inverseMatrix.mapPoints(pointScratch);

            float totalScale = Math.max(0.001f, baseScale * userScale);
            float snapMapUnits = snapTouchPx / totalScale;

            SriLankaMapLoader.DistrictFeature hit = SriLankaMapLoader.findDistrictAtPoint(
                    mapData, pointScratch[0], pointScratch[1], snapMapUnits);

            if (hit != null) {
                focusAndZoomToDistrict(hit.name);
                if (onDistrictTapListener != null) {
                    onDistrictTapListener.onDistrictTapped(hit.name);
                }
                return true;
            }
            return false;
        }

        @Override
        public boolean onDoubleTap(MotionEvent e) {
            resetZoom();
            return true;
        }
    }
}

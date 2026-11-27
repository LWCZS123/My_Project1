package com.example.my_project1.utils.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewParent;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * ElasticOverScrollHelper - 丝滑的边界弹性拉伸与物理回弹效果
 * -----------------------------------------------------------
 * 1. 基于可逆双曲阻尼曲线（Rubber-Band），拉出与推回完全对称无粘滞。
 * 2. 兼容子 View 消费 ACTION_DOWN 的场景，首帧自动校准锚点，避免跳变。
 * 3. 支持多指切换防跳变，并禁用系统原生 EdgeEffect 避免冲突。
 * 4. 松手后基于阻尼弹簧物理模型（含松手速度）回弹归位。
 * 5. 支持 RecyclerView 快速惯性滑动撞击边界时的轻微弹性缓冲。
 */
public class ElasticOverScrollHelper implements View.OnTouchListener {

    private static final float RUBBER_BAND_COEFF = 0.55f;
    private static final float MAX_OVER_SCROLL_DP = 180f;
    private static final float SPRING_STIFFNESS = 260f;
    private static final float SPRING_DAMPING_RATIO = 0.96f; // 接近临界阻尼，柔和不晃眼

    private final View targetView;
    private final float maxDistancePx;

    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private float lastScreenY = 0f;
    private float dragOffset = 0f;
    private boolean hasValidDown = false;
    private boolean isOverScrolling = false;
    private boolean flingBounceTriggered = false;

    private VelocityTracker velocityTracker;
    private ValueAnimator springAnimator;

    public static ElasticOverScrollHelper attach(View view) {
        view.setOverScrollMode(View.OVER_SCROLL_NEVER);
        ElasticOverScrollHelper helper = new ElasticOverScrollHelper(view);
        view.setOnTouchListener(helper);
        helper.attachFlingBounceIfSupported();
        return helper;
    }

    public ElasticOverScrollHelper(View targetView) {
        this.targetView = targetView;
        float density = targetView.getResources().getDisplayMetrics().density;
        this.maxDistancePx = density * MAX_OVER_SCROLL_DP;
    }

    private void attachFlingBounceIfSupported() {
        if (targetView instanceof RecyclerView) {
            RecyclerView rv = (RecyclerView) targetView;
            rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                    if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                        flingBounceTriggered = false;
                    } else if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        flingBounceTriggered = false;
                    }
                }

                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    if (isOverScrolling || flingBounceTriggered || dy == 0) return;
                    if (recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_SETTLING) return;

                    boolean hitTop = dy < 0 && !recyclerView.canScrollVertically(-1);
                    boolean hitBottom = dy > 0 && !recyclerView.canScrollVertically(1);
                    if (hitTop || hitBottom) {
                        flingBounceTriggered = true;
                        float impulseVelocity = Math.max(-1800f, Math.min(1800f, -dy * 22f));
                        if (Math.abs(impulseVelocity) > 120f) {
                            startSpringBounce(impulseVelocity);
                        }
                    }
                }
            });
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View v, MotionEvent event) {
        initVelocityTrackerIfNeeded();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelSpringAnimator();
                activePointerId = event.getPointerId(0);
                lastScreenY = getPointerScreenY(event, 0);
                hasValidDown = true;
                flingBounceTriggered = false;
                dragOffset = inverseRubberBand(targetView.getTranslationY());
                isOverScrolling = Math.abs(targetView.getTranslationY()) > 0.5f;
                velocityTracker.clear();
                addMovementInScreenSpace(event);
                break;

            case MotionEvent.ACTION_POINTER_DOWN: {
                int index = event.getActionIndex();
                activePointerId = event.getPointerId(index);
                lastScreenY = getPointerScreenY(event, index);
                hasValidDown = true;
                break;
            }

            case MotionEvent.ACTION_POINTER_UP: {
                int pointerIndex = event.getActionIndex();
                int pointerId = event.getPointerId(pointerIndex);
                if (pointerId == activePointerId) {
                    int newIndex = pointerIndex == 0 ? 1 : 0;
                    if (newIndex < event.getPointerCount()) {
                        activePointerId = event.getPointerId(newIndex);
                        lastScreenY = getPointerScreenY(event, newIndex);
                    }
                }
                break;
            }

            case MotionEvent.ACTION_MOVE: {
                int pointerIndex = activePointerId == MotionEvent.INVALID_POINTER_ID
                        ? 0 : event.findPointerIndex(activePointerId);
                if (pointerIndex < 0 || pointerIndex >= event.getPointerCount()) {
                    pointerIndex = 0;
                    activePointerId = event.getPointerId(0);
                }

                float currentScreenY = getPointerScreenY(event, pointerIndex);
                if (!hasValidDown) {
                    // 子 View 消费了 ACTION_DOWN 时，首帧仅初始化锚点，避免跳变
                    cancelSpringAnimator();
                    lastScreenY = currentScreenY;
                    hasValidDown = true;
                    dragOffset = inverseRubberBand(targetView.getTranslationY());
                    isOverScrolling = Math.abs(targetView.getTranslationY()) > 0.5f;
                    velocityTracker.clear();
                    addMovementInScreenSpace(event);
                    return false;
                }

                addMovementInScreenSpace(event);
                float deltaY = currentScreenY - lastScreenY;
                lastScreenY = currentScreenY;

                if (Math.abs(deltaY) < 0.01f) {
                    return isOverScrolling;
                }

                boolean canScrollUp = targetView.canScrollVertically(-1);
                boolean canScrollDown = targetView.canScrollVertically(1);

                if (isOverScrolling) {
                    if (dragOffset == 0f) {
                        resetOverScrollImmediate();
                    } else {
                        float nextDrag = dragOffset + deltaY;
                        // 反向推回原点时无缝交还给列表正常滚动
                        if ((dragOffset > 0f && nextDrag <= 0f) || (dragOffset < 0f && nextDrag >= 0f)) {
                            resetOverScrollImmediate();
                            return false;
                        }
                        dragOffset = nextDrag;
                        targetView.setTranslationY(applyRubberBand(dragOffset));
                        return true;
                    }
                }

                boolean pullingDownAtTop = !canScrollUp && deltaY > 0f;
                boolean pullingUpAtBottom = !canScrollDown && deltaY < 0f;

                if (pullingDownAtTop || pullingUpAtBottom) {
                    isOverScrolling = true;
                    dragOffset = inverseRubberBand(targetView.getTranslationY()) + deltaY;
                    requestParentDisallowIntercept(true);
                    targetView.setTranslationY(applyRubberBand(dragOffset));
                    return true;
                }
                break;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                float releaseVelocity = 0f;
                if (velocityTracker != null) {
                    velocityTracker.computeCurrentVelocity(1000, 4000f);
                    if (activePointerId != MotionEvent.INVALID_POINTER_ID) {
                        releaseVelocity = velocityTracker.getYVelocity(activePointerId);
                    }
                    recycleVelocityTracker();
                }

                hasValidDown = false;
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                requestParentDisallowIntercept(false);

                if (isOverScrolling || Math.abs(targetView.getTranslationY()) > 0.5f) {
                    isOverScrolling = false;
                    dragOffset = 0f;
                    startSpringBounce(releaseVelocity * 0.45f);
                }
                break;
        }
        return false;
    }

    /**
     * 使用屏幕坐标系计算触摸点 Y，避免 targetView.translationY 变化引入反馈抖动。
     */
    private float getPointerScreenY(MotionEvent event, int pointerIndex) {
        float rawOffset = event.getRawY() - event.getY(0);
        return event.getY(pointerIndex) + rawOffset;
    }

    private void addMovementInScreenSpace(MotionEvent event) {
        if (velocityTracker == null) return;
        MotionEvent copy = MotionEvent.obtain(event);
        float offsetX = event.getRawX() - event.getX();
        float offsetY = event.getRawY() - event.getY();
        copy.offsetLocation(offsetX, offsetY);
        velocityTracker.addMovement(copy);
        copy.recycle();
    }

    private float applyRubberBand(float offset) {
        if (offset == 0f) return 0f;
        float abs = Math.abs(offset);
        float damped = (maxDistancePx * RUBBER_BAND_COEFF * abs)
                / (maxDistancePx + RUBBER_BAND_COEFF * abs);
        return offset > 0f ? damped : -damped;
    }

    private float inverseRubberBand(float translation) {
        if (Math.abs(translation) < 0.5f) return 0f;
        float abs = Math.min(Math.abs(translation), maxDistancePx * 0.98f);
        float raw = (maxDistancePx * abs) / (RUBBER_BAND_COEFF * (maxDistancePx - abs));
        return translation > 0f ? raw : -raw;
    }

    private void resetOverScrollImmediate() {
        dragOffset = 0f;
        isOverScrolling = false;
        targetView.setTranslationY(0f);
        requestParentDisallowIntercept(false);
    }

    private void requestParentDisallowIntercept(boolean disallow) {
        ViewParent parent = targetView.getParent();
        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow);
        }
    }

    private void cancelSpringAnimator() {
        if (springAnimator != null && springAnimator.isRunning()) {
            springAnimator.cancel();
        }
        springAnimator = null;
    }

    private void startSpringBounce(float initialVelocityPxPerSec) {
        cancelSpringAnimator();

        final float startY = targetView.getTranslationY();
        if (Math.abs(startY) < 0.5f && Math.abs(initialVelocityPxPerSec) < 50f) {
            targetView.setTranslationY(0f);
            return;
        }

        final float dampingCoeff = (float) (2.0 * SPRING_DAMPING_RATIO * Math.sqrt(SPRING_STIFFNESS));
        final float[] state = new float[]{startY, initialVelocityPxPerSec, 0f}; // [pos, vel, lastTimeMs]

        springAnimator = ValueAnimator.ofFloat(0f, 1f);
        springAnimator.setDuration(1200L);
        springAnimator.setInterpolator(new LinearInterpolator());
        springAnimator.addUpdateListener(animation -> {
            if (!targetView.isAttachedToWindow()) {
                animation.cancel();
                return;
            }
            long nowMs = animation.getCurrentPlayTime();
            float dt = (nowMs - state[2]) / 1000f;
            state[2] = nowMs;
            if (dt <= 0f) return;
            // 限制单步 dt 防止掉帧时数值发散
            dt = Math.min(dt, 0.032f);

            int subSteps = 2;
            float subDt = dt / subSteps;
            for (int i = 0; i < subSteps; i++) {
                float accel = -SPRING_STIFFNESS * state[0] - dampingCoeff * state[1];
                state[1] += accel * subDt;
                state[0] += state[1] * subDt;
            }

            if (Math.abs(state[0]) < 0.35f && Math.abs(state[1]) < 15f && nowMs > 40L) {
                targetView.setTranslationY(0f);
                animation.cancel();
                return;
            }
            targetView.setTranslationY(state[0]);
        });
        springAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!isOverScrolling && Math.abs(targetView.getTranslationY()) < 1f) {
                    targetView.setTranslationY(0f);
                }
            }
        });
        springAnimator.start();
    }

    private void initVelocityTrackerIfNeeded() {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        }
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }
}

package com.vision.overlay;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class AutoWeChatService extends AccessibilityService {
    private Handler handler = new Handler(Looper.getMainLooper());
    private static AutoWeChatService instance;

    public static AutoWeChatService getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {
        instance = null;
    }

    public void sendNow() {
        SharedPreferences sp = getSharedPreferences("WeChatAutoConfig", MODE_PRIVATE);
        String target = sp.getString("target", "文件传输助手");
        String msg = sp.getString("msg", "你好");
        executeSend(target, msg);
    }

    private void executeSend(String target, String msg) {
        performGlobalAction(GLOBAL_ACTION_HOME);
        handler.postDelayed(() -> {
            openApp("com.tencent.mm");
            handler.postDelayed(() -> {
                clickNodeByText("搜索");
                handler.postDelayed(() -> {
                    inputTextToEdit(target);
                    handler.postDelayed(() -> {
                        clickNodeByText(target);
                        handler.postDelayed(() -> {
                            inputTextToEdit(msg);
                            handler.postDelayed(() -> {
                                clickNodeByText("发送");
                                handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_BACK), 1000);
                            }, 1000);
                        }, 1500);
                    }, 1500);
                }, 1000);
            }, 1000);
        }, 2000);
    }

    private void openApp(String packageName) {
        android.content.Intent intent = getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent != null) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }

    private boolean clickNodeByText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
        for (AccessibilityNodeInfo node : nodes) {
            if (node.isClickable()) {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return true;
            } else {
                AccessibilityNodeInfo parent = node.getParent();
                if (parent != null && parent.isClickable()) {
                    parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return true;
                }
            }
        }
        return false;
    }

    private void inputTextToEdit(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        AccessibilityNodeInfo inputNode = findEditText(root);
        if (inputNode != null) {
            inputNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            inputNode.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            Bundle arguments = new Bundle();
            arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);
        }
    }

    private AccessibilityNodeInfo findEditText(AccessibilityNodeInfo node) {
        if (node == null) return null;
        CharSequence className = node.getClassName();
        if (className != null && "android.widget.EditText".equals(className.toString())) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo result = findEditText(node.getChild(i));
            if (result != null) return result;
        }
        return null;
    }
}

package com.sulin.code.beantojson.action;

import com.google.common.collect.Sets;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import com.sulin.code.beantojson.bean.BeanFieldInfo;
import com.sulin.code.beantojson.util.BeanParse;

import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class BeanToJson extends AnAction {
    protected static final Gson gson;

    public static final String beanToJsonNotifyGroup = "BeanToJsonNotifyGroup";

    static {
        gson = new GsonBuilder().setPrettyPrinting().create();
    }

    protected String actionName() {
        return "Json";
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        // 1. 取编辑器与 PsiFile（省掉 getDataContext()）
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        PsiFile psiFile = e.getData(CommonDataKeys.PSI_FILE);
        if (editor == null || psiFile == null) return;

        // 2. 取光标偏移量
        int offset = editor.getCaretModel().getOffset();

        // 3. 找到最里层 PsiClass（支持嵌套类、lambda、匿名内部类）
        PsiElement elementAt = psiFile.findElementAt(offset);
        PsiClass targetClass = PsiTreeUtil.getParentOfType(elementAt, PsiClass.class);
        if (targetClass == null) {
            return;
        }

        try {
            List<BeanFieldInfo> fields = BeanParse.parse(targetClass, Sets.newHashSet(targetClass.getName()));
            String json = toStringHook(fields);
            StringSelection selection = new StringSelection(json);
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(selection, selection);
            String message = "Convert " + targetClass.getName() + " to " + actionName() + " success, copied to clipboard.";
            Notifications.Bus.notify(
                    new Notification(
                            beanToJsonNotifyGroup,        // 通知分组（会在 Settings → Notifications 里出现）
                            message,
                            NotificationType.INFORMATION),   // 级别：INFO/WARNING/ERROR
                    editor.getProject());
        } catch (Exception ex) {
            ex.printStackTrace();
            System.out.println(ex);
            String message = "Convert " + targetClass.getName() + " to " + actionName() + " have exception:" + ex.getMessage();
            Notifications.Bus.notify(
                    new Notification(
                            beanToJsonNotifyGroup,        // 通知分组（会在 Settings → Notifications 里出现）
                            message,
                            NotificationType.ERROR),   // 级别：INFO/WARNING/ERROR
                    editor.getProject());
        }
    }

    protected String toStringHook(List<BeanFieldInfo> fields) {
        return gson.toJson(converterToJsonMap(fields));
    }

    /**
     * 用于递归的converter
     */
    protected Map<String, Object> converterToJsonMap(List<BeanFieldInfo> fields) {
        Map<String, Object> re = new HashMap<>();
        if (fields == null || fields.isEmpty()) {
            return re;
        }
        for (BeanFieldInfo field : fields) {
            BeanFieldInfo.TypeClassify typeClassify = field.getTypeClassify();
            //base or enum
            if (typeClassify == BeanFieldInfo.TypeClassify.BASE || typeClassify == BeanFieldInfo.TypeClassify.ENUM) {
                re.put(field.getFieldName(), field.getValue());
            }
            //array
            if (typeClassify == BeanFieldInfo.TypeClassify.ARRAY) {

                if (field.getDeepTypeClassify() == BeanFieldInfo.TypeClassify.BASE) {
                    re.put(field.getFieldName(), field.getValue());
                } else {
                    re.put(field.getFieldName(), List.of(converterToJsonMap(field.getEmbeddedFields())));
                }
            }
            //object
            if (typeClassify == BeanFieldInfo.TypeClassify.OBJECT) {
                re.put(field.getFieldName(), converterToJsonMap(field.getEmbeddedFields()));
            }
        }
        return re;
    }

}

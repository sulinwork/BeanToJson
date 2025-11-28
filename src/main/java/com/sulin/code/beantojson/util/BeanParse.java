package com.sulin.code.beantojson.util;

import com.google.common.collect.Sets;
import com.intellij.psi.*;
import com.intellij.psi.javadoc.PsiDocComment;
import com.intellij.psi.javadoc.PsiDocToken;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.util.PsiTypesUtil;
import com.intellij.psi.util.PsiUtil;
import com.sulin.code.beantojson.bean.BeanFieldInfo;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

public class BeanParse {
    private static final String pattern = "yyyy-MM-dd HH:mm:ss";
    private static final DateFormat df = new SimpleDateFormat(pattern);
    private static final Map<String, Object> normalTypes = new HashMap<>();

    private static boolean isNormalType(String typeName) {
        return normalTypes.containsKey(typeName);
    }

    static {

        normalTypes.put("Boolean", false);
        normalTypes.put("Byte", 0);
        normalTypes.put("Short", Short.valueOf((short) 0));
        normalTypes.put("Integer", 0);
        normalTypes.put("Long", 0L);
        normalTypes.put("Float", 0.0F);
        normalTypes.put("Double", 0.0D);
        normalTypes.put("String", "");
        normalTypes.put("BigDecimal", 0.0);
        normalTypes.put("Date", df.format(new Date()));
        normalTypes.put("Timestamp", System.currentTimeMillis());
        normalTypes.put("LocalDate", LocalDate.now().toString());
        normalTypes.put("LocalTime", LocalTime.now().toString());
        normalTypes.put("LocalDateTime", LocalDateTime.now().toString());

    }

    public static List<BeanFieldInfo> parse(PsiClass targetClass, Set<String> classNames) {
        return Arrays.stream(targetClass.getAllFields())
                .map(field -> parse(field, classNames))
                .toList();
    }

    public static BeanFieldInfo parse(PsiField field, Set<String> classNames) {

        return StrategySelector.init(field, BeanParse::buildCommonBeanFieldInfo)

                //java 基本类型
                .register(f -> f.getType() instanceof PsiPrimitiveType, (f, beanField) -> {
                    beanField.setType(f.getType().getCanonicalText());
                    beanField.setValue(PsiTypesUtil.getDefaultValue(f.getType()));
                    return beanField;
                })
                //java基本类型对应的包装类型
                .register(f -> isNormalType(f.getType().getPresentableText()), (f, beanField) -> {
                    beanField.setValue(normalTypes.get(f.getType().getPresentableText()));
                    return beanField;
                })
                //数组
                .register(f -> f.getType() instanceof PsiArrayType, (f, beanField) -> {

                    PsiType deepType = f.getType().getDeepComponentType();
                    String deepTypeName = deepType.getPresentableText();

                    beanField.setTypeClassify(BeanFieldInfo.TypeClassify.ARRAY);
                    beanField.setDeepType(deepTypeName);


                    if (deepType instanceof PsiPrimitiveType) {
                        beanField.setDeepType(deepType.getCanonicalText());
                        beanField.setValue(List.of(PsiTypesUtil.getDefaultValue(deepType)));
                    } else if (isNormalType(deepTypeName)) {
                        beanField.setValue(List.of(normalTypes.get(deepTypeName)));
                    } else {
                        PsiClass deepTypePsiClass = PsiUtil.resolveClassInType(deepType);
                        if (Objects.nonNull(deepTypePsiClass) && !classNames.contains(deepTypePsiClass.getName())) {
                            beanField.setDeepTypeClassify(BeanFieldInfo.TypeClassify.OBJECT);
                            HashSet<String> newClass = Sets.newHashSet(classNames);
                            newClass.add(deepTypePsiClass.getName());
                            List<BeanFieldInfo> embeddedFields = parse(deepTypePsiClass, newClass);
                            beanField.setEmbeddedFields(embeddedFields);
                        }
                    }
                    return beanField;
                })
                //数组
                .register(f -> f.getType().getPresentableText().contains("List"), (f, beanField) -> {
                    PsiType iterableType = PsiUtil.extractIterableTypeParameter(f.getType(), false);
                    PsiClass iterableClass = PsiUtil.resolveClassInClassTypeOnly(iterableType);

                    beanField.setTypeClassify(BeanFieldInfo.TypeClassify.ARRAY);

                    if (Objects.isNull(iterableClass)) {
                        return beanField;
                    }
                    String classTypeName = iterableClass.getName();

                    beanField.setDeepType(classTypeName);

                    if (isNormalType(classTypeName)) {
                        beanField.setValue(List.of(normalTypes.get(classTypeName)));
                    } else {
                        if (!classNames.contains(iterableClass.getName())) {
                            beanField.setDeepTypeClassify(BeanFieldInfo.TypeClassify.OBJECT);
                            HashSet<String> newClass = Sets.newHashSet(classNames);
                            newClass.add(iterableClass.getName());
                            List<BeanFieldInfo> embeddedFields = parse(iterableClass, newClass);
                            beanField.setEmbeddedFields(embeddedFields);
                        }
                    }
                    return beanField;
                })
                .register(f -> Optional.ofNullable(PsiUtil.resolveClassInClassTypeOnly(f.getType())).map(PsiClass::isEnum).orElse(false), (f, beanField) -> {
                    beanField.setTypeClassify(BeanFieldInfo.TypeClassify.ENUM);
                    List<String> namelist = new ArrayList<>();
                    PsiField[] fieldList = PsiUtil.resolveClassInClassTypeOnly(f.getType()).getFields();
                    for (PsiField inf : fieldList) {
                        if (inf instanceof PsiEnumConstant) {
                            namelist.add(f.getName());
                        }
                    }
                    beanField.setType("enum");
                    beanField.setDeepType(f.getType().getPresentableText());
                    beanField.setValue(String.join("|", namelist));
                    beanField.setEnumValues(namelist);
                    return beanField;
                })
                .register(f -> true, (f, beanField) -> {
                    beanField.setTypeClassify(BeanFieldInfo.TypeClassify.OBJECT);
                    PsiClass referencePsiClass = PsiUtil.resolveClassInType(f.getType());
                    if (Objects.nonNull(referencePsiClass) && !classNames.contains(referencePsiClass.getName())) {
                        //递归
                        HashSet<String> newClass = Sets.newHashSet(classNames);
                        newClass.add(referencePsiClass.getName());
                        List<BeanFieldInfo> embeddedFields = parse(referencePsiClass, newClass);
                        beanField.setEmbeddedFields(embeddedFields);
                        return beanField;
                    }
                    return beanField;
                })
                .execute();
    }

    private static BeanFieldInfo buildCommonBeanFieldInfo(PsiField field) {
        BeanFieldInfo beanFieldInfo = new BeanFieldInfo();
        beanFieldInfo.setFieldName(field.getName());
        beanFieldInfo.setComment(getFiledComment(field));
        beanFieldInfo.setType(field.getType().getPresentableText());
        return beanFieldInfo;
    }


    /**
     * 获取字段注释 支持doc注释和行内注释
     */
    public static String getFiledComment(PsiField field) {
        PsiDocComment docComment = field.getDocComment();
        if (docComment != null) {
            return Arrays.stream(field.getDocComment()
                            .getDescriptionElements())
                    .filter(e -> e instanceof PsiDocToken)
                    .map(PsiElement::getText)
                    .map(String::trim)
                    .collect(Collectors.joining("\n"));
        }
        Collection<PsiComment> psiComments = PsiTreeUtil.collectElementsOfType(field, PsiComment.class);
        //支持行内注释//这种
        PsiComment lineComment = psiComments
                .stream()
                .filter(e -> e.getTokenType() == JavaTokenType.END_OF_LINE_COMMENT)
                .reduce((a, b) -> b)
                .orElse(null);
        if (lineComment != null) {
            return lineComment.getText().substring(2).trim();
        }
        //支持行内注释 /* */
        PsiComment cStyleComment = psiComments
                .stream()
                .filter(e -> e.getTokenType() == JavaTokenType.C_STYLE_COMMENT)
                .reduce((a, b) -> b)
                .orElse(null);
        if (cStyleComment != null) {
            return cStyleComment.getText().substring(2, cStyleComment.getText().length() - 2).trim();
        }
        return "";
    }
}

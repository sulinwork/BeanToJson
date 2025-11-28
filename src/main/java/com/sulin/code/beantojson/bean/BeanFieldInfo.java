package com.sulin.code.beantojson.bean;


import java.util.List;

public class BeanFieldInfo {
    private String fieldName;
    private String comment;
    //类型
    private String type;

    private TypeClassify typeClassify = TypeClassify.BASE;
    //List 数组 存在泛型的类型
    private String deepType;
    private TypeClassify deepTypeClassify = TypeClassify.BASE;

    private Object value;

    private List<BeanFieldInfo> embeddedFields;

    private List<String> enumValues;

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<String> getEnumValues() {
        return enumValues;
    }

    public void setEnumValues(List<String> enumValues) {
        this.enumValues = enumValues;
    }

    public String getDeepType() {
        return deepType;
    }

    public void setDeepType(String deepType) {
        this.deepType = deepType;
    }


    public List<BeanFieldInfo> getEmbeddedFields() {
        return embeddedFields;
    }

    public void setEmbeddedFields(List<BeanFieldInfo> embeddedFields) {
        this.embeddedFields = embeddedFields;
    }

    public TypeClassify getTypeClassify() {
        return typeClassify;
    }

    public void setTypeClassify(TypeClassify typeClassify) {
        this.typeClassify = typeClassify;
    }

    public TypeClassify getDeepTypeClassify() {
        return deepTypeClassify;
    }

    public void setDeepTypeClassify(TypeClassify deepTypeClassify) {
        this.deepTypeClassify = deepTypeClassify;
    }

    public static enum TypeClassify {
        BASE,
        ARRAY,
        OBJECT,
        ENUM
    }
}

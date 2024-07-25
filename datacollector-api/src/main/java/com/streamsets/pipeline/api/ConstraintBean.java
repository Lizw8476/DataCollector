package com.streamsets.pipeline.api;

public class ConstraintBean implements Constraint {
   private String constraintSetting;
   private String constraintValue;
   private String[] permittedValues;
   private String[] prohibitedValues;

   public ConstraintBean() {
   }

   public ConstraintBean(Constraint annotation) {
      this.setConstraintSetting(annotation.constraintSetting());
      this.setConstraintValue(annotation.constraintValue());
      this.setPermittedValues(annotation.permittedValues());
      this.setProhibitedValues(annotation.prohibitedValues());
   }

   public String getConstraintSetting() {
      return this.constraintSetting;
   }

   public void setConstraintSetting(String constraintSetting) {
      this.constraintSetting = constraintSetting;
   }

   public String getConstraintValue() {
      return this.constraintValue;
   }

   public void setConstraintValue(String constraintValue) {
      this.constraintValue = constraintValue;
   }

   public String[] getPermittedValues() {
      return this.permittedValues;
   }

   public void setPermittedValues(String[] permittedValues) {
      this.permittedValues = permittedValues;
   }

   public String[] getProhibitedValues() {
      return this.prohibitedValues;
   }

   public void setProhibitedValues(String[] prohibitedValues) {
      this.prohibitedValues = prohibitedValues;
   }

   public String constraintSetting() {
      return this.getConstraintSetting();
   }

   public String constraintValue() {
      return this.getConstraintValue();
   }

   public String[] permittedValues() {
      return this.getPermittedValues();
   }

   public String[] prohibitedValues() {
      return this.getProhibitedValues();
   }

   public Class annotationType() {
      return Constraint.class;
   }
}

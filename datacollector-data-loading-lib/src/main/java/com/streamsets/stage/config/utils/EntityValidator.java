package com.streamsets.stage.config.utils;

import java.util.regex.Pattern;

public class EntityValidator {
   private static final String TABLE_NAME_REGEX = "^(\".{1,256}\")$|^([A-Za-z_][A-Za-z0-9_$]{0,255})$|^([A-Za-z_][A-Za-z0-9_$]{0,255})(\\.([A-Za-z_][A-Za-z0-9_$]{0,255})){0,2}$";
   private static final Pattern EL_VAR_PATTERN = Pattern.compile("^[^\"\\s]*\\$\\{.*}[^\"\\s]*$");
   public static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^(\".{1,256}\")$|^([A-Za-z_][A-Za-z0-9_$]{0,255})$|^([A-Za-z_][A-Za-z0-9_$]{0,255})(\\.([A-Za-z_][A-Za-z0-9_$]{0,255})){0,2}$");

   public static boolean validate(String tableName) {
      return validate(tableName, TABLE_NAME_PATTERN);
   }

   public static boolean validate(String tableName, Pattern tableNamePattern) {
      return tableNamePattern.matcher(tableName).matches();
   }

   public static boolean validateElVar(String elVarExpression) {
      return EL_VAR_PATTERN.matcher(elVarExpression).matches();
   }

   private EntityValidator() {
   }
}

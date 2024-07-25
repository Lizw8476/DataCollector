package com.streamsets.pipeline.lib.xml.xpath;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.impl.XMLChar;
import com.streamsets.pipeline.lib.xml.Constants;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class XPathValidatorUtil {
   private static final String VALID_PREDICATE = "\\[(?:(?:[0-9]+)|(?:@([^=]+)='[^']*'))\\]";
   private static final Pattern VALID_PREDICATE_PATTERN = Pattern.compile("\\[(?:(?:[0-9]+)|(?:@([^=]+)='[^']*'))\\]");

   public static String getXPathValidationError(String expression) {
      if (Strings.isNullOrEmpty(expression)) {
         return "expression cannot be empty";
      } else if (expression.charAt(0) != '/') {
         if (expression.indexOf(47) < 0) {
            return XMLChar.isValidName(expression) ? null : "invalid element name: " + expression;
         } else {
            return "XPath expression must start with /";
         }
      } else {
         boolean firstEmptyStringSeen = false;
         String[] var2 = expression.split(Constants.PATH_SEPARATOR);
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            String str = var2[var4];
            if (Strings.isNullOrEmpty(str)) {
               if (firstEmptyStringSeen) {
                  return "descendent-or-self (//) is not allowed";
               }

               firstEmptyStringSeen = true;
            } else {
               int predicateStartInd = str.indexOf(91);
               String elementName = str;
               if (predicateStartInd > 0) {
                  elementName = str.substring(0, predicateStartInd);
                  String predicate = str.substring(predicateStartInd);
                  Matcher matcher = VALID_PREDICATE_PATTERN.matcher(predicate);
                  if (!matcher.matches()) {
                     return "invalid predicate: " + predicate;
                  }

                  String attributeName = matcher.group(1);
                  if (!Strings.isNullOrEmpty(attributeName) && !XMLChar.isValidName(attributeName)) {
                     return "attribute name is not valid: " + attributeName;
                  }
               }

               if (!"*".equals(elementName) && !XMLChar.isValidName(elementName)) {
                  return "invalid element name: " + elementName;
               }
            }
         }

         return null;
      }
   }

   public static Set getNamespacePrefixes(String expression) {
      Set prefixes = new HashSet();
      String[] var2 = expression.split(Constants.PATH_SEPARATOR);
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String str = var2[var4];
         int prefixSeparatorInd = str.indexOf(58);
         if (prefixSeparatorInd >= 0) {
            prefixes.add(str.substring(0, prefixSeparatorInd));
         }
      }

      return prefixes;
   }
}

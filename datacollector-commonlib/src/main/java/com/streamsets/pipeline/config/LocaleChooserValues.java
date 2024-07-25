package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.ChooserValues;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class LocaleChooserValues implements ChooserValues {
   private static final List VALUES = new ArrayList();
   private static final List LABELS = new ArrayList();

   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      return VALUES;
   }

   public List getLabels() {
      return LABELS;
   }

   public static Locale getLocale(String key) {
      Utils.checkNotNull(key, "key");
      String[] split = key.split(",", 3);
      switch (split.length) {
         case 1:
            return new Locale(split[0]);
         case 2:
            return new Locale(split[0], split[1]);
         case 3:
            return new Locale(split[0], split[1], split[2]);
         default:
            throw new IllegalArgumentException(Utils.format("Invalid Locale '{}'", new Object[]{key}));
      }
   }

   static {
      Set seen = new HashSet();
      Map labelToValue = new HashMap();
      Locale[] var2 = Locale.getAvailableLocales();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         Locale locale = var2[var4];
         StringBuilder sb = new StringBuilder();
         if (!locale.getLanguage().isEmpty()) {
            sb.append(locale.getLanguage());
         }

         if (!locale.getCountry().isEmpty()) {
            sb.append(",").append(locale.getCountry());
         }

         if (!locale.getVariant().isEmpty()) {
            sb.append(",").append(locale.getVariant());
         }

         String key = sb.toString();
         if (!key.isEmpty() && !seen.contains(key)) {
            labelToValue.put(locale.getDisplayName(), key);
            seen.add(key);
         }
      }

      List names = new ArrayList(labelToValue.keySet());
      Collections.sort(names);
      Iterator var9 = names.iterator();

      while(var9.hasNext()) {
         String name = (String)var9.next();
         String key = (String)labelToValue.get(name);
         VALUES.add(key);
         LABELS.add(name);
      }

   }
}

package com.streamsets.datacollector.el;

import com.streamsets.datacollector.rules.AlertInfoEL;
import com.streamsets.datacollector.rules.DriftRuleEL;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.DataUnitsEL;
import com.streamsets.pipeline.lib.el.MathEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.StringEL;
import com.streamsets.pipeline.lib.el.TimeEL;

public class RuleELRegistry {
   public static final String ALERT = "alert";
   public static final String GENERAL = "general";
   public static final String DRIFT = "drift";
   private static final String[] FAMILIES = new String[]{"alert", "general", "drift"};

   private RuleELRegistry() {
   }

   public static String[] getFamilies() {
      return FAMILIES;
   }

   public static Class<?>[] getRuleELs(String family) {
      Utils.checkNotNull(family, "family");
      switch (family) {
         case "general":
            return new Class[]{RecordEL.class, StringEL.class, MathEL.class, DataUnitsEL.class, RuntimeEL.class, JvmEL.class, TimeEL.class};
         case "drift":
            return new Class[]{RecordEL.class, StringEL.class, DataUnitsEL.class, RuntimeEL.class, JvmEL.class, DriftRuleEL.class};
         case "alert":
            return new Class[]{RecordEL.class, StringEL.class, RuntimeEL.class, JvmEL.class, AlertInfoEL.class};
         default:
            throw new IllegalArgumentException(Utils.format("Invalid data rule family '{}'", new Object[]{family}));
      }
   }
}

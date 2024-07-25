package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;

public class LogMinerStartArguments {
   private static final String ARGUMENTS_DELIMITER = ", ";

   public static String set(boolean useOnlineCatalog, Optional startChange, Optional stopChange) {
      ArrayList arguments = new ArrayList();
      String startOptionsArgument = LogMinerStartArguments.StartOptions.set(useOnlineCatalog);
      if (StringUtils.isNotEmpty(startOptionsArgument)) {
         arguments.add(startOptionsArgument);
      }

      String startChangeArgument = LogMinerStartArguments.StartChange.set(startChange);
      if (StringUtils.isNotEmpty(startChangeArgument)) {
         arguments.add(startChangeArgument);
      }

      String stopChangeArgument = LogMinerStartArguments.StopChange.set(stopChange);
      if (StringUtils.isNotEmpty(stopChangeArgument)) {
         arguments.add(stopChangeArgument);
      }

      return String.join(", ", arguments);
   }

   public static class StartOptions {
      private static final String KEY = "options => %s";
      private static final String OPTIONS_DELIMITER = " + ";
      private static final String NO_OPTIONS = "";
      private static final String OPTION_DICT_FROM_ONLINE_CATALOG = "dbms_logmnr.dict_from_online_catalog";

      public static String set(boolean useOnlineCatalog) {
         ArrayList options = new ArrayList();
         if (useOnlineCatalog) {
            options.add("dbms_logmnr.dict_from_online_catalog");
         }

         return options.isEmpty() ? "" : String.format("options => %s", String.join(" + ", options));
      }
   }

   public static class StartChange {
      private static final String KEY = "startscn => %s";

      public static String set(Optional startChange) {
         return String.format("startscn => %s", ((BigDecimal)startChange.get()).toPlainString());
      }
   }

   public static class StopChange {
      private static final String KEY = "endscn => %s";

      public static String set(Optional stopChange) {
         return String.format("endscn => %s", ((BigDecimal)stopChange.get()).toPlainString());
      }
   }
}

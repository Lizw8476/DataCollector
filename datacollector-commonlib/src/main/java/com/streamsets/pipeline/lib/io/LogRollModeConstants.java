package com.streamsets.pipeline.lib.io;

class LogRollModeConstants {
   private static final String YYYY_REGEX = "\\.[0-9]{4}";
   static final String YYYY_WW_REGEX = "\\.[0-9]{4}-[0-9]{2}";
   static final String YYYY_MM_REGEX = "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)";
   static final String YYYY_MM_DD_REGEX = "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}";
   static final String YYYY_MM_DD_HH_REGEX = "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}-[0-9]{2}";
   static final String YYYY_MM_DD_HH_MM_REGEX = "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}-[0-9]{2}-[0-9]{2}";

   private LogRollModeConstants() {
   }
}

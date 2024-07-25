package com.streamsets.pipeline.lib.jdbc.parser.sql;

public class ParseUtilParameters {
   boolean lobsEnabled;
   int maxLobSize;
   boolean callerIsSource;
   private static final boolean DEFAULT_LOBS_ENABLED = false;
   private static final int DEFAULT_MAX_LOB_SIZE = 0;
   private static final boolean DEFAULT_CALLER_IS_SOURCE = false;

   public ParseUtilParameters(boolean lobsEnabled, int maxLobSize, boolean callerIsSource) {
      this.maxLobSize = maxLobSize;
      this.lobsEnabled = lobsEnabled;
      this.callerIsSource = callerIsSource;
   }

   public ParseUtilParameters() {
      this(false, 0, false);
   }
}

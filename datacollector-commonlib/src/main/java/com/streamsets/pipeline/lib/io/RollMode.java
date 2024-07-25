package com.streamsets.pipeline.lib.io;

import java.io.IOException;
import java.util.Comparator;

public interface RollMode {
   String getLiveFileName();

   String getPattern();

   boolean isFirstAcceptable(String var1);

   boolean isCurrentAcceptable(String var1);

   boolean isFileRolled(LiveFile var1) throws IOException;

   Comparator getComparator();
}

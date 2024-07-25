package com.streamsets.pipeline.lib.http.logging;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import org.glassfish.jersey.logging.LoggingFeature;
import org.glassfish.jersey.logging.LoggingFeature.Verbosity;

public class VerbosityChooserValues extends BaseEnumChooserValues {
   public static final String DEFAULT_VERBOSITY_STR = "HEADERS_ONLY";
   public static final LoggingFeature.Verbosity DEFAULT_VERBOSITY = Verbosity.valueOf("HEADERS_ONLY");

   public VerbosityChooserValues() {
      super(LoggingFeature.Verbosity.class);
   }
}

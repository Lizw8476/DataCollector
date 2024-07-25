package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;

public final class OffsetHelper {
   public static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapperForOffsets");
   public static final char QUOTE = '\'';
   public static final char ARROW = '=';
   public static final char COMMA = ',';
   public static final String SPACER = " - ";
   public static final String OFFSET_VERSION_NODE_NAME = "offsetVersion";
   public static final String JACOCO_INJECTED_METHOD = "$jacocoInit";
}

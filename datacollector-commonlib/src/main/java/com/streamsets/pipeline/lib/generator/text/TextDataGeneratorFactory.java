package com.streamsets.pipeline.lib.generator.text;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.config.TextFieldMissingAction;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang.StringEscapeUtils;

public class TextDataGeneratorFactory extends DataGeneratorFactory {
   static final String KEY_PREFIX = "text.";
   public static final String FIELD_PATH_KEY = "text.fieldPath";
   static final String FIELD_PATH_DEFAULT = "";
   public static final String MISSING_FIELD_ACTION_KEY = "missingField";
   public static final TextFieldMissingAction MISSING_FIELD_ACTION_DEFAULT;
   public static final String RECORD_SEPARATOR_IF_NULL_KEY = "text.recordSeparatorIfNull";
   static final boolean RECORD_SEPARATOR_IF_NULL_DEFAULT = false;
   public static final String RECORD_SEPARATOR_KEY = "text.recordSeparator";
   public static final String RECORD_SEPARATOR_DEFAULT = "\\n";
   public static final Map CONFIGS;
   public static final Set MODES;
   private final String fieldPath;
   private final boolean recordSeparatorIfNullDefault;
   private final String recordSeparator;
   private final TextFieldMissingAction missingAction;

   public TextDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.fieldPath = (String)settings.getConfig("text.fieldPath");
      this.recordSeparatorIfNullDefault = (Boolean)settings.getConfig("text.recordSeparatorIfNull");
      this.recordSeparator = StringEscapeUtils.unescapeJava((String)settings.getConfig("text.recordSeparator"));
      this.missingAction = (TextFieldMissingAction)settings.getConfig("missingField");
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new TextCharDataGenerator(this.createWriter(os), this.fieldPath, this.recordSeparatorIfNullDefault, this.recordSeparator, this.missingAction);
   }

   static {
      MISSING_FIELD_ACTION_DEFAULT = TextFieldMissingAction.ERROR;
      Map configs = new HashMap();
      configs.put("text.fieldPath", "");
      configs.put("text.recordSeparatorIfNull", false);
      configs.put("text.recordSeparator", "\\n");
      configs.put("missingField", MISSING_FIELD_ACTION_DEFAULT);
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}

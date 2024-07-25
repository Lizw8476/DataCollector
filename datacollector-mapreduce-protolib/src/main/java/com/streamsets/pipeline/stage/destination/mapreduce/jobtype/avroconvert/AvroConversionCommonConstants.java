package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert;

public abstract class AvroConversionCommonConstants {
   public static final String INPUT_FILE = AvroConversionCommonConstants.class.getCanonicalName() + ".input";
   public static final String OUTPUT_DIR = AvroConversionCommonConstants.class.getCanonicalName() + ".output";
   public static final String KEEP_INPUT_FILE = AvroConversionCommonConstants.class.getCanonicalName() + ".keep_input_file";
   public static final String OVERWRITE_TMP_FILE = AvroConversionCommonConstants.class.getCanonicalName() + ".overwrite_tmp_file";
}

package com.streamsets.pipeline.lib.converter;

public class AvroParquetConstants {
   public static final String COMPRESSION_CODEC_NAME = AvroParquetConstants.class.getCanonicalName() + ".compression_codec";
   public static final String ROW_GROUP_SIZE = AvroParquetConstants.class.getCanonicalName() + ".row_group_size";
   public static final String PAGE_SIZE = AvroParquetConstants.class.getCanonicalName() + ".page_size";
   public static final String DICTIONARY_PAGE_SIZE = AvroParquetConstants.class.getCanonicalName() + ".dictionary_page_size";
   public static final String MAX_PADDING_SIZE = AvroParquetConstants.class.getCanonicalName() + ".max_padding_size";
   public static final String TMP_PREFIX = ".avro_to_parquet_tmp_conversion_";
   public static final String TIMEZONE = AvroParquetConstants.class.getCanonicalName() + ".data_timezone";
}

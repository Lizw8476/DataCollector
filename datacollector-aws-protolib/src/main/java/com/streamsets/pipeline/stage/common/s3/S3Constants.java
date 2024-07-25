package com.streamsets.pipeline.stage.common.s3;

public class S3Constants {
   public static final String S3_CONFIG_BEAN_PREFIX = "s3TargetConfigBean.";
   public static final String S3_TM_CONFIG_PREFIX = "s3TargetConfigBean.tmConfig.";
   public static final String S3_SSE_CONFIG_PREFIX = "s3TargetConfigBean.sseConfig.";
   public static final String S3_CONFIG_PREFIX = "s3TargetConfigBean.s3Config.";
   public static final String EL_PREFIX = "${";
   public static final String BUCKET_TEMPLATE = "bucketTemplate";
   public static final String PARTITION_TEMPLATE = "partitionTemplate";
   public static final String TIME_DRIVER_TEMPLATE = "timeDriverTemplate";
   public static final String BUCKET_DOES_NOT_EXIST = "The specified bucket does not exist";
   public static final String FORWARD_SLASH = "/";
}

package com.streamsets.pipeline.stage.cloudstorage.executor.property;

import com.streamsets.pipeline.stage.cloudstorage.executor.entity.BlobObjectConfig;

public class ConfigNames {
   public static final String CONNECTION_BEAN_NAME = "connection";
   public static final String CREDENTIALS_CONFIG_PREFIX = "config.credentialsConfig";
   public static final String TASK_CONFIG_PREFIX = "config.taskConfig";
   public static final String CREDENTIALS_PROVIDER_CONFIG = "credentialsProvider";
   public static final String TASK_CONFIG = "task";
   public static final String BUCKET_CONFIG = "bucket";
   public static final String OBJECT_CONFIG = "object";
   public static final String CONTENT_CONFIG = "content";
   public static final String SOURCE_BUCKET_CONFIG = "sourceBucket";
   public static final String SOURCE_OBJECT_CONFIG = "sourceObject";
   public static final String TARGET_BUCKET_CONFIG = "targetBucket";
   public static final String TARGET_OBJECT_CONFIG = "targetObject";
   public static final String METADATA_CONFIG = "metadata";
   public static final String METADATA_KEY_CONFIG = "metadata.key";
   public static final String METADATA_VALUE_CONFIG = "metadata.value";
   public static final String QUALIFIED_CREDENTIALS_PROVIDER_CONFIG = "config.credentialsConfig.connection.credentialsProvider";
   public static final String QUALIFIED_TASK_CONFIG = "config.taskConfig.task";
   public static final String QUALIFIED_BUCKET_CONFIG = "config.taskConfig.bucket";
   public static final String QUALIFIED_OBJECT_CONFIG = "config.taskConfig.object";
   public static final String QUALIFIED_CONTENT_CONFIG = "config.taskConfig.content";
   public static final String QUALIFIED_SOURCE_BUCKET_CONFIG = "config.taskConfig.sourceBucket";
   public static final String QUALIFIED_SOURCE_OBJECT_CONFIG = "config.taskConfig.sourceObject";
   public static final String QUALIFIED_TARGET_BUCKET_CONFIG = "config.taskConfig.targetBucket";
   public static final String QUALIFIED_TARGET_OBJECT_CONFIG = "config.taskConfig.targetObject";
   public static final String QUALIFIED_METADATA_CONFIG = "config.taskConfig.metadata";
   public static final BlobObjectConfig objectConfig = new BlobObjectConfig("bucket", "object", "content", "metadata");
   public static final BlobObjectConfig sourceObjectConfig = new BlobObjectConfig("sourceBucket", "sourceObject", "content", "metadata");
   public static final BlobObjectConfig targetObjectConfig = new BlobObjectConfig("targetBucket", "targetObject", "content", "metadata");
}

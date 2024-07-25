package com.streamsets.pipeline.lib.client;

public class Constants {
   public static final String CREATION_TIME_AZURE_PROP = "Creation-Time";
   public static final String LAST_MODIFIED_AZURE_PROP = "Last-Modified";
   public static final String ETAG_AZURE_PROP = "Etag";
   public static final String CONTENT_TYPE_AZURE_PROP = "Content-Type";
   public static final String CONTENT_ENCODING_AZURE_PROP = "Content-Encoding";
   public static final String CONTENT_LANGUAGE_AZURE_PROP = "Content-Language";
   public static final String CONTENT_MD5_AZURE_PROP = "Content-MD5";
   public static final String CONTENT_DISPOSITION_AZURE_PROP = "Content-Disposition";
   public static final String CACHE_CONTROL_AZURE_PROP = "Cache-Control";
   public static final String BLOB_SEQUENCE_NUMBER_PROP = "x-ms-blob-sequence-number";
   public static final String CONTENT_BLOB_TYPE_PROP = "BlobType";
   public static final String CONTENT_LAST_ACCESS_TIME_PROP = "LastAccessTime";
   public static final String PERMISSIONS_DATALAKE_PROP = "permissions";
   public static final String CONTAINER_METADATA = "container";
   public static final String OBJECT_KEY_METADATA = "objectKey";
   public static final String SIZE_METADATA = "size";
   public static final String CONT_TOKEN_KEY = "continuationToken";
   public static final int PAGE_ALIGN = 512;

   private Constants() {
   }
}

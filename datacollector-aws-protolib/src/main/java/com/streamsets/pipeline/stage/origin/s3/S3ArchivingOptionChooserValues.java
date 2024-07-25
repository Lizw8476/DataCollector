package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class S3ArchivingOptionChooserValues extends BaseEnumChooserValues {
   public S3ArchivingOptionChooserValues() {
      super(new S3ArchivingOption[]{S3ArchivingOption.MOVE_TO_PREFIX, S3ArchivingOption.MOVE_TO_BUCKET, S3ArchivingOption.COPY_TO_PREFIX, S3ArchivingOption.COPY_TO_BUCKET});
   }
}

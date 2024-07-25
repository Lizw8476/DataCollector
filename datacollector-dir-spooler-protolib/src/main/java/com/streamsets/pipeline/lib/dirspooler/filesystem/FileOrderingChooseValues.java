package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FileOrderingChooseValues extends BaseEnumChooserValues {
   public FileOrderingChooseValues() {
      super(new FileOrdering[]{FileOrdering.TIMESTAMP, FileOrdering.LEXICOGRAPHICAL});
   }
}

package com.streamsets.pipeline.stage.destination.syslog;

import com.cloudbees.syslog.MessageFormat;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class MessageFormatChooserValues extends BaseEnumChooserValues {
   public MessageFormatChooserValues() {
      super(MessageFormat.class);
   }
}

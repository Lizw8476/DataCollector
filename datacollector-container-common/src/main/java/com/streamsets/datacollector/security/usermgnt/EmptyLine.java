package com.streamsets.datacollector.security.usermgnt;

import java.util.regex.Pattern;

public class EmptyLine extends Line {
   public static final Pattern PATTERN = Pattern.compile("^\\b*$");

   public EmptyLine() {
      super(Line.Type.EMPTY, "");
   }
}

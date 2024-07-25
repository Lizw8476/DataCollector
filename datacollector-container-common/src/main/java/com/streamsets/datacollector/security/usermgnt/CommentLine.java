package com.streamsets.datacollector.security.usermgnt;

import java.util.regex.Pattern;

public class CommentLine extends Line {
   public static final Pattern PATTERN = Pattern.compile("^\\b*#.*$");

   public CommentLine(String value) {
      super(Line.Type.COMMENT, value);
   }
}

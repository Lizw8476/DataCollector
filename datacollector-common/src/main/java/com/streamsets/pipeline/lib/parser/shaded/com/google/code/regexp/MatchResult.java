package com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp;

import java.util.List;
import java.util.Map;

public interface MatchResult extends java.util.regex.MatchResult {
   List orderedGroups();

   Map namedGroups();

   String group(String var1);

   int start(String var1);

   int end(String var1);
}

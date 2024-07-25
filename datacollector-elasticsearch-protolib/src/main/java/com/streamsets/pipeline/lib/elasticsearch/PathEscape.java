package com.streamsets.pipeline.lib.elasticsearch;

import java.net.URISyntaxException;

public interface PathEscape {
   String escape(String var1) throws URISyntaxException;
}

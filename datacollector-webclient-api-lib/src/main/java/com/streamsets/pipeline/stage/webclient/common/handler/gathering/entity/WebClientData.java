package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity;

import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public interface WebClientData extends AutoCloseable {
   DataParser parser(WebClientRealm var1);
}

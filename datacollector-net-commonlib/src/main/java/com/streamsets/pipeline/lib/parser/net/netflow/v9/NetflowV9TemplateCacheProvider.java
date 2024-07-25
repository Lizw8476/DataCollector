package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import com.google.common.cache.Cache;

public interface NetflowV9TemplateCacheProvider {
   Cache getFlowSetTemplateCache();
}

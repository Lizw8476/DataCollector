package com.streamsets.pipeline.stage.webclient.common.pagination.endpoint;

import java.util.Optional;

public interface WebClientEndpointProvider {
   Optional get() throws InterruptedException;

   Optional poll();

   void add(String var1) throws InterruptedException;
}

package com.streamsets.datacollector.http;

import com.fasterxml.jackson.core.JsonGenerator;
import java.io.IOException;

public interface GaugeValue {
   void serialize(JsonGenerator var1) throws IOException;
}

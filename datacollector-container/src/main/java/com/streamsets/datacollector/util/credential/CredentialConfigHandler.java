package com.streamsets.datacollector.util.credential;

import com.streamsets.datacollector.config.ConfigDefinition;
import org.apache.commons.lang3.tuple.Pair;

interface CredentialConfigHandler {
   Object handleCredential(Pair<ConfigDefinition, Object> var1, ConfigContext var2);
}

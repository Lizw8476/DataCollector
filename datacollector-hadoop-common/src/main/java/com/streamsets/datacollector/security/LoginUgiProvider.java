package com.streamsets.datacollector.security;

import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.security.UserGroupInformation;

public abstract class LoginUgiProvider {
   public abstract UserGroupInformation getLoginUgi(Configuration var1) throws IOException;
}

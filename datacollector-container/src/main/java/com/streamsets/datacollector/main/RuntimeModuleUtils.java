package com.streamsets.datacollector.main;

import com.streamsets.datacollector.http.WebServerTask;
import com.streamsets.datacollector.security.usermgnt.NoOpUsersManager;
import com.streamsets.datacollector.security.usermgnt.TrxUsersManager;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;

import static com.streamsets.datacollector.http.WebServerTask.HTTP_AUTHENTICATION_LOGIN_MODULE;
import static com.streamsets.datacollector.http.WebServerTask.HTTP_AUTHENTICATION_LOGIN_MODULE_DEFAULT;

public class RuntimeModuleUtils {
   public static UsersManager provideUsersManager(RuntimeInfo runtimeInfo, Configuration configuration) {
      String loginModule = configuration.get(HTTP_AUTHENTICATION_LOGIN_MODULE, HTTP_AUTHENTICATION_LOGIN_MODULE_DEFAULT);
      UsersManager usersManager = new NoOpUsersManager();
      if (!runtimeInfo.isDPMEnabled() && "file".equals(loginModule)) {
         String auth = configuration.get("http.authentication", "none");
         switch (auth) {
            case "form":
            case "digest":
            case "basic":
               try {
                  usersManager = new TrxUsersManager(new File(runtimeInfo.getConfigDir(), auth + "-realm.properties"));
               } catch (IOException var8) {
                  throw new RuntimeException(var8.toString(), var8);
               }
            case "none":
               break;
            default:
               throw new RuntimeException(Utils.format("Invalid Authentication Login Module '{}', must be one of '{}'", new Object[]{auth, WebServerTask.LOGIN_MODULES}));
         }
      }

      return (UsersManager)usersManager;
   }
}

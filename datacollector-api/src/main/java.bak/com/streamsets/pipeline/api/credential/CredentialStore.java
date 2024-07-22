package com.streamsets.pipeline.api.credential;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface CredentialStore {
   String GROUPS_SECRET_SUFFIX = "-groups";

   List init(Context var1);

   CredentialValue get(String var1, String var2, String var3) throws StageException;

   void destroy();

   default String getGroupsSecretName(String name) {
      return name + "-groups";
   }

   public interface Context {
      String getId();

      ConfigIssue createConfigIssue(ErrorCode var1, Object... var2);

      String getConfig(String var1);

      String getStreamSetsConfigDir();
   }

   public interface ConfigIssue {
   }
}

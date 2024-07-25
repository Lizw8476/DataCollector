package com.streamsets.datacollector.store;

import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.ResourceType;
import java.util.Map;
import java.util.Set;

public interface AclStoreTask extends Task {
   Acl createAcl(String var1, ResourceType var2, long var3, String var5) throws PipelineStoreException;

   Acl saveAcl(String var1, Acl var2) throws PipelineException;

   Acl getAcl(String var1) throws PipelineException;

   void deleteAcl(String var1);

   void validateReadPermission(String var1, UserJson var2) throws PipelineException;

   void validateWritePermission(String var1, UserJson var2) throws PipelineException;

   void validateExecutePermission(String var1, UserJson var2) throws PipelineException;

   boolean isPermissionGranted(String var1, Set var2, UserJson var3) throws PipelineException;

   Map getSubjectsInAcls() throws PipelineException;

   void updateSubjectsInAcls(Map var1) throws PipelineException;
}

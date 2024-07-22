package com.streamsets.pipeline.api.credential;

import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface ManagedCredentialStore extends CredentialStore {
   void store(List var1, String var2, String var3) throws StageException;

   void delete(String var1) throws StageException;

   List getNames() throws StageException;
}

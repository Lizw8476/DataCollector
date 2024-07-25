package com.streamsets.pipeline.api.credential;

import com.streamsets.pipeline.api.StageException;

public interface CredentialValue {
   String get() throws StageException;
}

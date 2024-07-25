package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import okhttp3.Authenticator;

public interface OkHttpAuthenticatorCreator {
   Authenticator create();
}

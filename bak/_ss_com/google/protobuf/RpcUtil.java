package _ss_com.google.protobuf;

public final class RpcUtil {
   private RpcUtil() {
   }

   public static RpcCallback specializeCallback(RpcCallback originalCallback) {
      return originalCallback;
   }

   public static RpcCallback generalizeCallback(final RpcCallback originalCallback, final Class originalClass, final Message defaultInstance) {
      return new RpcCallback() {
         public void run(Message parameter) {
            Message typedParameter;
            try {
               typedParameter = (Message)originalClass.cast(parameter);
            } catch (ClassCastException var4) {
               typedParameter = RpcUtil.copyAsType(defaultInstance, parameter);
            }

            originalCallback.run(typedParameter);
         }
      };
   }

   private static Message copyAsType(Message typeDefaultInstance, Message source) {
      return typeDefaultInstance.newBuilderForType().mergeFrom(source).build();
   }

   public static RpcCallback newOneTimeCallback(final RpcCallback originalCallback) {
      return new RpcCallback() {
         private boolean alreadyCalled = false;

         public void run(Object parameter) {
            synchronized(this) {
               if (this.alreadyCalled) {
                  throw new AlreadyCalledException();
               }

               this.alreadyCalled = true;
            }

            originalCallback.run(parameter);
         }
      };
   }

   public static final class AlreadyCalledException extends RuntimeException {
      private static final long serialVersionUID = 5469741279507848266L;

      public AlreadyCalledException() {
         super("This RpcCallback was already called and cannot be called multiple times.");
      }
   }
}

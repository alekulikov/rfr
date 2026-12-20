package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserFixture;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;
import java.util.stream.IntStream;

public class UserExtension implements BeforeEachCallback, ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(UserExtension.class);
  private static final String USER_FIXTURE = "userFixture";

  @Override
  public void beforeEach(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    IntStream.range(0, parameters.length)
        .filter(index -> parameters[index].isAnnotationPresent(User.class))
        .forEach(index -> {
          UserFixture fixture = new UserFixture(TestUser.random());
          context.getStore(NAMESPACE).put(USER_FIXTURE + index, fixture);
          fixture.create();
        });
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return extensionContext.getTestMethod()
        .filter(parameterContext.getDeclaringExecutable()::equals)
        .isPresent()
        && parameterContext.isAnnotated(User.class)
        && parameterContext.getParameter().getType() == TestUser.class;
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return extensionContext.getStore(NAMESPACE)
        .get(USER_FIXTURE + parameterContext.getIndex(), UserFixture.class)
        .user();
  }
}

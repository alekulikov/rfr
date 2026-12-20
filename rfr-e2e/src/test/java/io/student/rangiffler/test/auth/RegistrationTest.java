package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserFixture;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("deep")
@UsePlaywright
public class RegistrationTest {

  @Test
  void letsNewUserRegisterAndSignIn(Page page) {
    try (UserFixture userFixture = new UserFixture(TestUser.random())) {
      TestUser user = userFixture.user();
      new LandingPage(page)
          .open()
          .goToRegister()
          .fillRegistrationForm(user.username(), user.password())
          .submit()
          .checkThatRegistrationSucceeded()
          .goToSignIn()
          .goToLogin()
          .signIn(user.username(), user.password())
          .checkThatPageIsOpened()
          .header()
          .goToProfile()
          .checkThatOpenedFor(user.username());
    }
  }
}

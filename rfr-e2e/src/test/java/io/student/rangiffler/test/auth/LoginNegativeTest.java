package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.student.rangiffler.utils.RandomDataUtils.randomPassword;
import static io.student.rangiffler.utils.RandomDataUtils.randomUsername;

@Tag("deep")
@UsePlaywright
final class LoginNegativeTest {

  private static final String BAD_CREDENTIALS = "Bad credentials";

  @Test
  void doesNotSignInWithWrongPassword(@User TestUser user, Page page) {
    new LandingPage(page)
        .open()
        .login()
        .signInWithInvalidCredentials(user.username(), user.password() + "wrong")
        .checkThatErrorIs(BAD_CREDENTIALS);
  }

  @Test
  void doesNotSignInWithNonExistentUser(Page page) {
    new LandingPage(page)
        .open()
        .login()
        .signInWithInvalidCredentials(randomUsername(), randomPassword())
        .checkThatErrorIs(BAD_CREDENTIALS);
  }
}

package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.utils.RandomDataUtils;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("deep")
@UsePlaywright
public class LoginNegativeTest {

  @Test
  void rejectsWrongPassword(@User TestUser user, Page page) {
    new LandingPage(page)
        .open()
        .goToLogin()
        .tryToSignIn(user.username(), RandomDataUtils.password())
        .checkThatSignInFailed();
  }

  @Test
  void rejectsNonExistentUser(Page page) {
    TestUser user = TestUser.random();
    new LandingPage(page)
        .open()
        .goToLogin()
        .tryToSignIn(user.username(), user.password())
        .checkThatSignInFailed();
  }
}

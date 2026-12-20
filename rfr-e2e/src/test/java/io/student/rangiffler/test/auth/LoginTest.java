package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("deep")
@UsePlaywright
public class LoginTest {

  @Test
  void letsExistingUserSignIn(@User TestUser user, Page page) {
    new LandingPage(page)
        .open()
        .goToLogin()
        .signIn(user.username(), user.password())
        .checkThatPageIsOpened()
        .header()
        .goToProfile()
        .checkThatOpenedFor(user.username());
  }
}

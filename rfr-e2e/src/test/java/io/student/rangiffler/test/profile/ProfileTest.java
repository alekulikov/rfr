package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.ProfilePage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("deep")
@UsePlaywright
public class ProfileTest {

  @Test
  void letsUserSaveProfileFieldsAndReadThemAfterReload(@User TestUser user, Page page) {
    openProfile(user, page)
        .setAvatar(user.avatar())
        .checkThatAvatarIs(user.avatarDataUrl())
        .fillProfileForm(user.firstName(), user.surname(), "Germany")
        .save()
        .checkThatProfileIsSaved()
        .reload()
        .checkThatOpenedFor(user.username())
        .checkThatProfileContains(user.firstName(), user.surname(), "Germany", user.avatarDataUrl());
  }

  @Test
  void letsUserRestoreSavedValuesWithReset(@User TestUser user, Page page) {
    TestUser unsaved = TestUser.random().withAvatar("img/other-avatar.png");
    openProfile(user, page)
        .setAvatar(user.avatar())
        .checkThatAvatarIs(user.avatarDataUrl())
        .fillProfileForm(user.firstName(), user.surname(), "Germany")
        .save()
        .checkThatProfileIsSaved()
        .setAvatar(unsaved.avatar())
        .checkThatAvatarIs(unsaved.avatarDataUrl())
        .fillProfileForm(unsaved.firstName(), unsaved.surname(), "France")
        .reset()
        .checkThatProfileContains(user.firstName(), user.surname(), "Germany", user.avatarDataUrl());
  }

  @Test
  void letsUserChangeLocation(@User TestUser user, Page page) {
    openProfile(user, page)
        .checkThatLocationIs(user.location())
        .setLocation("Germany")
        .save()
        .checkThatProfileIsSaved()
        .reload()
        .checkThatOpenedFor(user.username())
        .checkThatLocationIs("Germany");
  }

  private ProfilePage openProfile(TestUser user, Page page) {
    return new LandingPage(page)
        .open()
        .goToLogin()
        .signIn(user.username(), user.password())
        .header()
        .goToProfile();
  }
}

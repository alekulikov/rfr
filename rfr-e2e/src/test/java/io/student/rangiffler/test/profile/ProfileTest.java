package io.student.rangiffler.test.profile;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.ProfilePage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.Objects;

@Tag("deep")
@UsePlaywright
final class ProfileTest {

  @Test
  void savesEachFieldAndReadsItAfterReload(@User TestUser user, Page page) {
    Path avatar = classpathFile("img/avatar.png");
    String firstName = "Ivan";
    String surname = "Petrov";
    String location = "Germany";
    openProfileAs(page, user)
        .fillProfileForm(firstName, surname, location)
        .setAvatar(avatar)
        .save()
        .checkThatProfileIsUpdated()
        .reload()
        .checkThatUsernameIs(user.username())
        .checkThatFirstNameIs(firstName)
        .checkThatSurnameIs(surname)
        .checkThatLocationIs(location)
        .checkThatAvatarIsSet();
  }

  @Test
  void restoresSavedValuesAfterReset(@User TestUser user, Page page) {
    Path avatar = classpathFile("img/avatar.png");
    String firstName = "Ivan";
    String surname = "Petrov";
    String location = "Germany";
    String unsavedFirstName = "Lev";
    String unsavedSurname = "Tolstoy";
    String unsavedLocation = "Spain";
    ProfilePage profile = openProfileAs(page, user);
    profile.fillProfileForm(firstName, surname, location)
        .save()
        .checkThatProfileIsUpdated();
    profile.fillProfileForm(unsavedFirstName, unsavedSurname, unsavedLocation)
        .setAvatar(avatar)
        .checkThatFirstNameIs(unsavedFirstName)
        .checkThatSurnameIs(unsavedSurname)
        .checkThatLocationIs(unsavedLocation)
        .checkThatAvatarIsSet()
        .reset()
        .checkThatFirstNameIs(firstName)
        .checkThatSurnameIs(surname)
        .checkThatLocationIs(location)
        .checkThatAvatarIsNotSet();
  }

  @Test
  void changesCountryAndReadsItAfterReload(@User TestUser user, Page page) {
    String defaultLocation = "Russian Federation";
    String newLocation = "France";
    openProfileAs(page, user)
        .checkThatLocationIs(defaultLocation)
        .setLocation(newLocation)
        .save()
        .checkThatProfileIsUpdated()
        .reload()
        .checkThatLocationIs(newLocation);
  }

  private static ProfilePage openProfileAs(Page page, TestUser user) {
    return new LandingPage(page)
        .open()
        .login()
        .signIn(user.username(), user.password())
        .checkThatMainElementsVisible()
        .header()
        .goToProfile();
  }

  private static Path classpathFile(String name) {
    URL resource = ProfileTest.class.getClassLoader().getResource(name);
    try {
      return Path.of(Objects.requireNonNull(resource, "Classpath resource not found: " + name).toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException(String.format("Cannot convert classpath resource %s to a path", name), e);
    }
  }
}

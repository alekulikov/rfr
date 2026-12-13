package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

import java.nio.file.Path;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class ProfilePage {

  public static final String URL = TestConfig.frontUrl() + "/profile";

  private final Page page;
  private final Locator firstNameInput;
  private final Locator surnameInput;
  private final Locator usernameInput;
  private final Locator locationSelect;
  private final Locator locationOptions;
  private final Locator avatarInput;
  private final Locator avatarImage;
  private final Locator saveButton;
  private final Locator resetButton;
  private final Locator successAlert;

  public ProfilePage(Page page) {
    this.page = page;
    this.firstNameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("First Name").setExact(true));
    this.surnameInput = page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Surname").setExact(true));
    this.usernameInput = page.getByLabel("Username", new Page.GetByLabelOptions().setExact(true));
    this.locationSelect = page.getByRole(
        AriaRole.COMBOBOX, new Page.GetByRoleOptions().setName("Location").setExact(true));
    this.locationOptions = page.getByRole(AriaRole.OPTION);
    this.avatarInput = page.getByLabel("Update avatar", new Page.GetByLabelOptions().setExact(true));
    this.avatarImage = page.getByRole(AriaRole.MAIN).locator(".MuiAvatar-img");
    this.saveButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save").setExact(true));
    this.resetButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Reset").setExact(true));
    this.successAlert = page.getByRole(AriaRole.ALERT);
  }

  @Step("Открыть профиль")
  public ProfilePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Перезагрузить страницу профиля")
  public ProfilePage reload() {
    page.reload();
    return this;
  }

  @Step("Ввести имя {firstName}")
  public ProfilePage setFirstName(String firstName) {
    firstNameInput.fill(firstName);
    return this;
  }

  @Step("Ввести фамилию {surname}")
  public ProfilePage setSurname(String surname) {
    surnameInput.fill(surname);
    return this;
  }

  @Step("Выбрать страну {location}")
  public ProfilePage setLocation(String location) {
    locationSelect.click();
    locationOptions.filter(new Locator.FilterOptions().setHas(
        page.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName(location).setExact(true)))).click();
    return this;
  }

  @Step("Загрузить аватар из файла {photo}")
  public ProfilePage setAvatar(Path photo) {
    avatarInput.setInputFiles(photo);
    return this;
  }

  @Step("Заполнить профиль: имя {firstName}, фамилия {surname}, страна {location}")
  public ProfilePage fillProfileForm(String firstName, String surname, String location) {
    return setFirstName(firstName)
        .setSurname(surname)
        .setLocation(location);
  }

  @Step("Нажать «Save»")
  public ProfilePage save() {
    saveButton.click();
    return this;
  }

  @Step("Нажать «Reset»")
  public ProfilePage reset() {
    resetButton.click();
    return this;
  }

  @Step("Проверить, что в профиле указано имя пользователя {username}")
  public ProfilePage checkThatUsernameIs(String username) {
    assertThat(usernameInput).hasValue(username);
    return this;
  }

  @Step("Проверить, что в профиле указано имя {firstName}")
  public ProfilePage checkThatFirstNameIs(String firstName) {
    assertThat(firstNameInput).hasValue(firstName);
    return this;
  }

  @Step("Проверить, что в профиле указана фамилия {surname}")
  public ProfilePage checkThatSurnameIs(String surname) {
    assertThat(surnameInput).hasValue(surname);
    return this;
  }

  @Step("Проверить, что в профиле указана страна {location}")
  public ProfilePage checkThatLocationIs(String location) {
    assertThat(locationSelect.getByRole(
        AriaRole.IMG, new Locator.GetByRoleOptions().setName(location).setExact(true))).isVisible();
    return this;
  }

  @Step("Проверить, что в профиле отображается аватар")
  public ProfilePage checkThatAvatarIsSet() {
    assertThat(avatarImage).isVisible();
    assertThat(avatarImage).hasAttribute("src", Pattern.compile("^data:image/.+"));
    return this;
  }

  @Step("Проверить, что в профиле нет аватара")
  public ProfilePage checkThatAvatarIsNotSet() {
    assertThat(avatarImage).hasCount(0);
    return this;
  }

  @Step("Проверить, что профиль обновлён")
  public ProfilePage checkThatProfileIsUpdated() {
    assertThat(successAlert).hasText("Your profile is successfully updated");
    return this;
  }
}

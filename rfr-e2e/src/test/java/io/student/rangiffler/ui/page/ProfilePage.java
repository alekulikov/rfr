package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

import java.nio.file.Path;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class ProfilePage {

  public static final String URL = TestConfig.frontUrl() + "/profile";

  private final Page page;
  private final Locator heading;
  private final Locator avatarInput;
  private final Locator avatarImage;
  private final Locator firstNameInput;
  private final Locator surnameInput;
  private final Locator usernameInput;
  private final Locator locationSelect;
  private final Locator locationOptions;
  private final Locator resetButton;
  private final Locator saveButton;
  private final Locator updateAlert;

  public ProfilePage(Page page) {
    this.page = page;
    this.heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("My profile").setExact(true));
    this.avatarInput = page.getByLabel("Update avatar");
    this.avatarImage = page.getByRole(AriaRole.MAIN)
        .getByRole(AriaRole.IMG, new Locator.GetByRoleOptions().setName("").setExact(true));
    this.firstNameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("First Name").setExact(true));
    this.surnameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Surname").setExact(true));
    this.usernameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Username").setExact(true));
    this.locationSelect = page.getByRole(
        AriaRole.COMBOBOX, new Page.GetByRoleOptions().setName("Location").setExact(true));
    this.locationOptions = page.getByRole(AriaRole.OPTION);
    this.resetButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Reset").setExact(true));
    this.saveButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save").setExact(true));
    this.updateAlert = page.getByRole(AriaRole.ALERT);
  }

  @Step("Открыть страницу профиля")
  public ProfilePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Проверить, что открыт профиль пользователя {username}")
  public ProfilePage checkThatOpenedFor(String username) {
    assertThat(page).hasURL(URL);
    assertThat(heading).isVisible();
    assertThat(usernameInput).isDisabled();
    assertThat(usernameInput).hasValue(username);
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
    locationOptions.filter(new Locator.FilterOptions()
        .setHas(page.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName(location).setExact(true))))
        .click();
    return this;
  }

  @Step("Загрузить аватар из файла {avatar}")
  public ProfilePage setAvatar(Path avatar) {
    avatarInput.setInputFiles(avatar);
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

  @Step("Проверить, что профиль сохранён")
  public ProfilePage checkThatProfileIsSaved() {
    assertThat(updateAlert).hasText("Your profile is successfully updated");
    return this;
  }

  @Step("Проверить, что в профиле имя {firstName}")
  public ProfilePage checkThatFirstNameIs(String firstName) {
    assertThat(firstNameInput).hasValue(firstName);
    return this;
  }

  @Step("Проверить, что в профиле фамилия {surname}")
  public ProfilePage checkThatSurnameIs(String surname) {
    assertThat(surnameInput).hasValue(surname);
    return this;
  }

  @Step("Проверить, что в профиле страна {location}")
  public ProfilePage checkThatLocationIs(String location) {
    assertThat(locationSelect.filter(new Locator.FilterOptions()
        .setHas(page.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName(location).setExact(true)))))
        .isVisible();
    return this;
  }

  @Step("Проверить, что в профиле отображается загруженный аватар")
  public ProfilePage checkThatAvatarIs(String avatar) {
    assertThat(avatarImage).hasAttribute("src", avatar);
    return this;
  }

  @Step("Проверить, что профиль содержит имя {firstName}, фамилию {surname}, страну {location} и загруженный аватар")
  public ProfilePage checkThatProfileContains(String firstName, String surname, String location, String avatar) {
    return checkThatFirstNameIs(firstName)
        .checkThatSurnameIs(surname)
        .checkThatLocationIs(location)
        .checkThatAvatarIs(avatar);
  }
}

package net.os.goodcourses.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import net.os.goodcourses.form.SkillForm;
import net.os.goodcourses.form.AboutMeForm;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.service.EditProfileService;
import net.os.goodcourses.service.ProfileCourses;
import net.os.goodcourses.service.ProfileCourses.Snapshot;
import net.os.goodcourses.util.SecurityUtil;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.util.WebUtils;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class EditProfileController {

	@Autowired
	private EditProfileService editProfileService;

	@Autowired
	private ProfileCourses profileCourses;

	private static final String COURSE_FORMS = "profileCourseForms";

	@RequestMapping(value = "/edit", method = RequestMethod.GET)
	public String getEditProfile() {
		return "edit";
	}

	@RequestMapping(value = "/edit/skills", method = RequestMethod.GET)
	public String getEditSkills(Model model) {
		model.addAttribute("skillForm", new SkillForm(editProfileService.listSkills(SecurityUtil.getCurrentIdProfile())));
		return gotoSkillsJSP(model);
	}

	@RequestMapping(value = "/edit/skills", method = RequestMethod.POST)
	public String saveEditSkills(@Valid @ModelAttribute("skillForm") SkillForm form, BindingResult bindingResult, Model model) {
		if (bindingResult.hasErrors()) {
			return gotoSkillsJSP(model);
		}
		editProfileService.updateSkills(SecurityUtil.getCurrentIdProfile(), form.getItems());
		return "redirect:/my-profile";
	}

	private String gotoSkillsJSP(Model model) {
		model.addAttribute("skillCategories", editProfileService.listSkillCategories());
		return "edit/skills";
	}

	@RequestMapping(value = "/edit/about", method = RequestMethod.GET)
	public String getEditAbout(Model model) {
		model.addAttribute("aboutMeForm",
				new AboutMeForm(editProfileService.getAboutMe(SecurityUtil.getCurrentIdProfile())));
		return "edit/about";
	}

	@RequestMapping(value = "/edit/about", method = RequestMethod.POST)
	public String saveEditAbout(@Valid @ModelAttribute("aboutMeForm") AboutMeForm form,
			BindingResult bindingResult) {
		if (bindingResult.hasErrors()) {
			return "edit/about";
		}
		editProfileService.updateAboutMe(SecurityUtil.getCurrentIdProfile(), form.getAboutMe());
		return "redirect:/my-profile";
	}

	@RequestMapping(value = "/edit/courses", method = RequestMethod.GET)
	public String getEditCourses(Model model, HttpSession session) {
		ProfileCourses.Form form = profileCourses.form(SecurityUtil.getCurrentIdProfile());
		String key = UUID.randomUUID().toString();
		synchronized (WebUtils.getSessionMutex(session)) {
			LinkedHashMap<String, Snapshot> forms = courseForms(session);
			forms.put(key, form.snapshot());
			if (forms.size() > 10) {
				forms.remove(forms.keySet().iterator().next());
			}
			session.setAttribute(COURSE_FORMS, forms);
		}
		model.addAttribute("courses", form.courses());
		model.addAttribute("selections", form.snapshot().selections());
		model.addAttribute("selectionKey", key);
		return "edit/courses";
	}

	@RequestMapping(value = "/edit/courses", method = RequestMethod.POST)
	public String saveEditCourses(@RequestParam(value = "courseIds", required = false) Set<Long> ids,
			@RequestParam(value = "selectionKey", defaultValue = "") String key, HttpSession session) {
		Snapshot snapshot;
		synchronized (WebUtils.getSessionMutex(session)) {
			snapshot = courseForms(session).get(key);
		}
		profileCourses.save(SecurityUtil.getCurrentIdProfile(), snapshot, ids == null ? Set.of() : ids);
		return "redirect:/my-profile";
	}

	@SuppressWarnings("unchecked")
	private LinkedHashMap<String, Snapshot> courseForms(HttpSession session) {
		var forms = (LinkedHashMap<String, Snapshot>) session.getAttribute(COURSE_FORMS);
		return forms == null ? new LinkedHashMap<>() : forms;
	}

	@RequestMapping(value = "/my-profile")
	public String getMyProfile(@AuthenticationPrincipal CurrentProfile currentProfile, Model model) {
		if (Optional.ofNullable(currentProfile).isPresent()) {
			return "redirect:/" + currentProfile.getUsername();
		} else {
			return "redirect:/sign-in";
		}
	}
}

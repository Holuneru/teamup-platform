import { BrowserRouter, Routes, Route } from "react-router-dom";

import Landing from "./pages/Landing";

import Login from "./pages/Login";
import Register from "./pages/Register";

import Dashboard from "./pages/Dashboard";

import Home from "./pages/Home";
import UserProfile from "./pages/UserProfile";
import EditProfile from "./pages/EditProfile";
import Resume from "./pages/Resume";

import Projects from "./pages/Projects";
import ProjectDetails from "./pages/ProjectDetails";
import MyApplications from "./pages/MyApplications";
import Vacancies from "./pages/Vacancies";
import VacancyDetails from "./pages/VacancyDetails";

import MyProjects from "./pages/MyProjects";
import CreateProject from "./pages/CreateProject";

import ProjectApplications from "./pages/ProjectApplications";
import ProjectManage from "./pages/ProjectManage";
import ProjectWorkspace from "./pages/ProjectWorkspace";
import ProjectRecommendations from "./pages/ProjectRecommendations";

import Invitations from "./pages/Invitations";

import People from "./pages/People";
import InviteUser from "./pages/InviteUser";

import ParticipatingProjects from "./pages/ParticipatingProjects";
import Hackathons from "./pages/Hackathons";
import HackathonDetails from "./pages/HackathonDetails";
import Mentors from "./pages/Mentors";
import MentorDetails from "./pages/MentorDetails";
import Messages from "./pages/Messages";
import Notifications from "./pages/Notifications";


export default function AppRoutes() {

    return (

        <BrowserRouter>

            <Routes>

                <Route
                    path="/"
                    element={<Landing />}
                />

                <Route
                    path="/login"
                    element={<Login />}
                />

                <Route
                    path="/register"
                    element={<Register />}
                />

                <Route
                    path="/dashboard"
                    element={<Dashboard />}
                />

                <Route
                    path="/people"
                    element={<People />}
                />

                <Route
                    path="/home"
                    element={<Home />}
                />

                <Route
                    path="/profile"
                    element={<Home />}
                />

                <Route
                    path="/invite-user/:userId"
                    element={<InviteUser />}
                />

                <Route
                    path="/profile/:id"
                    element={<UserProfile />}
                />

                <Route
                    path="/profile/edit"
                    element={<EditProfile />}
                />

                <Route
                    path="/resume"
                    element={<Resume />}
                />

                <Route
                    path="/projects"
                    element={<Projects />}
                />

                <Route
                    path="/projects/:id"
                    element={<ProjectDetails />}
                />

                <Route
                    path="/vacancies"
                    element={<Vacancies />}
                />

                <Route
                    path="/vacancies/:id"
                    element={<VacancyDetails />}
                />

                <Route
                    path="/my-projects"
                    element={<MyProjects />}
                />

                <Route
                    path="/my-applications"
                    element={<MyApplications />}
                />

                <Route
                    path="/participating-projects"
                    element={<ParticipatingProjects />}
                />

                <Route
                    path="/create-project"
                    element={<CreateProject />}
                />

                <Route
                    path="/projects/:id/applications"
                    element={<ProjectApplications />}
                />

                <Route
                    path="/projects/:id/manage"
                    element={<ProjectManage />}
                />

                <Route
                    path="/projects/:id/workspace"
                    element={<ProjectWorkspace />}
                />

                <Route
                    path="/projects/:id/recommendations"
                    element={<ProjectRecommendations />}
                />

                <Route
                    path="/invitations"
                    element={<Invitations />}
                />

                <Route
                    path="/messages"
                    element={<Messages />}
                />

                <Route
                    path="/messages/:userId"
                    element={<Messages />}
                />

                <Route
                    path="/notifications"
                    element={<Notifications />}
                />

                <Route
                    path="/hackathons"
                    element={<Hackathons />}
                />

                <Route
                    path="/hackathons/:id"
                    element={<HackathonDetails />}
                />

                <Route
                    path="/mentors"
                    element={<Mentors />}
                />

                <Route
                    path="/mentors/:id"
                    element={<MentorDetails />}
                />

                <Route
                    path="*"
                    element={<h1>404 NOT FOUND</h1>}
                />

            </Routes>

        </BrowserRouter>

    );

}
import React, { useState, useEffect, useRef } from 'react';
import { 
  Compass, Users, MessageSquare, User, Plus, Heart, MessageCircle, 
  Send, Sparkles, MapPin, ChevronRight, Search, Check, Settings, 
  MoreVertical, Image as ImageIcon, Info, X, Edit3, Share2, Bookmark,
  Bell, LogOut, ArrowLeft, Shield, Camera, Filter, CheckCircle2, SlidersHorizontal
} from 'lucide-react';

// --- MOCK DATA & CONSTANTS ---
const CAMPUSES = [
  { id: 'northstar', name: 'Northstar University', location: 'Boston, MA', domain: 'northstar.edu' },
  { id: 'stanford', name: 'Stanford University', location: 'Palo Alto, CA', domain: 'stanford.edu' },
  { id: 'nyu', name: 'New York University', location: 'New York, NY', domain: 'nyu.edu' },
  { id: 'mit', name: 'MIT', location: 'Cambridge, MA', domain: 'mit.edu' },
  { id: 'iitb', name: 'IIT Bombay', location: 'Mumbai, IN', domain: 'iitb.ac.in' },
  { id: 'du', name: 'Delhi University', location: 'New Delhi, IN', domain: 'du.ac.in' }
];

const INTEREST_OPTIONS = [
  'Fitness', 'Music', 'Coding', 'Photography', 'Gaming', 
  'Startups', 'Movies', 'Reading', 'Travel', 'Design',
  'Art', 'AI & ML', 'Finance', 'Philosophy', 'Coffee'
];

const INITIAL_POSTS = [
  {
    id: 'post-1',
    author: 'Kieran Park',
    avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80',
    time: '1 hr ago',
    category: 'Design + making',
    content: "Tiny Things Show & Tell is tonight. Bring one thing you're building (or just bring yourself). No decks, no pressure, just good people.",
    image: 'https://images.unsplash.com/photo-1513542789411-b6a5d4f31634?w=600&auto=format&fit=crop&q=80',
    imageCaption: 'Tiny things, big ideas',
    likes: 42,
    liked: false,
    commentsCount: 8,
    comments: [
      { id: 'c1', author: 'Maya Lin', text: 'Bringing my custom mechanical keyboard layout!', time: '45m ago' },
      { id: 'c2', author: 'Alex Chen', text: 'See you there! Is room 404 open?', time: '20m ago' }
    ]
  },
  {
    id: 'post-2',
    author: 'Elena Rostova',
    avatar: 'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150&auto=format&fit=crop&q=80',
    time: '3 hrs ago',
    category: 'Study Together',
    content: "Looking for 2 more people to join our Systems Architecture study crew for the upcoming midterm. We meet at the library 3rd floor pods every Tuesday night ☕️",
    image: null,
    likes: 19,
    liked: true,
    commentsCount: 5,
    comments: [
      { id: 'c3', author: 'Devon Miles', text: 'I am down! Taking Systems with Prof. Vance.', time: '2 hrs ago' }
    ]
  },
  {
    id: 'post-3',
    author: 'Julian Thorne',
    avatar: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&auto=format&fit=crop&q=80',
    time: '5 hrs ago',
    category: 'Music',
    content: "Jam session at the quad amphitheater around 8 PM. Bring acoustic guitars, ukuleles, or just your vocal cords. Good vibes only!",
    image: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=600&auto=format&fit=crop&q=80',
    imageCaption: 'Sunset acoustic sessions',
    likes: 67,
    liked: false,
    commentsCount: 12,
    comments: []
  }
];

const INITIAL_HUBS = [
  {
    id: 'hub-1',
    name: 'Coding Club',
    category: 'Tech',
    description: 'Hackathons, late-night debugging, and building cool open-source side projects.',
    members: 342,
    joined: true,
    icon: '💻',
    image: 'https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=400&auto=format&fit=crop&q=80'
  },
  {
    id: 'hub-2',
    name: 'Gym Buddies',
    category: 'Sports',
    description: 'Find workout partners, spotters, and morning running groups on campus.',
    members: 512,
    joined: false,
    icon: '🏋️‍♂️',
    image: 'https://images.unsplash.com/photo-1534438327276-14e5300c3a48?w=400&auto=format&fit=crop&q=80'
  },
  {
    id: 'hub-3',
    name: 'Photography Circle',
    category: 'Arts',
    description: 'Campus photo walks, golden hour shoots, and analog film developing labs.',
    members: 188,
    joined: false,
    icon: '📷',
    image: 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=400&auto=format&fit=crop&q=80'
  },
  {
    id: 'hub-4',
    name: 'Startup Society',
    category: 'Social',
    description: 'Pitch ideas, find co-founders, and connect with alumni angel investors.',
    members: 275,
    joined: true,
    icon: '🚀',
    image: 'https://images.unsplash.com/photo-1556761175-5973dc0f32e7?w=400&auto=format&fit=crop&q=80'
  },
  {
    id: 'hub-5',
    name: 'Music Lovers',
    category: 'Arts',
    description: 'Vinyl trading, indie concert meetups, and dorm room jam sessions.',
    members: 410,
    joined: false,
    icon: '🎵',
    image: 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=400&auto=format&fit=crop&q=80'
  },
  {
    id: 'hub-6',
    name: 'Study Together',
    category: 'Academic',
    description: 'Silent study sessions, Pomodoro timers, and shared notes archives.',
    members: 630,
    joined: false,
    icon: '📚',
    image: 'https://images.unsplash.com/photo-1434030216411-0b793f4b4173?w=400&auto=format&fit=crop&q=80'
  }
];

const INITIAL_CHATS = [
  {
    id: 'chat-1',
    name: 'Elena Rostova',
    lastMessage: "I'll save that window table!",
    time: '10:42 AM',
    unread: 2,
    avatar: 'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150&auto=format&fit=crop&q=80',
    contextCard: 'From Systems study crew',
    messages: [
      { id: 'm1', sender: 'them', text: "Hey! Saw your study buddy post — I'm taking Systems too.", time: '10:30 AM' },
      { id: 'm2', sender: 'me', text: 'Nice, want to compare notes before the quiz?', time: '10:35 AM' },
      { id: 'm3', sender: 'them', text: "I'll save that window table!", time: '10:42 AM' }
    ]
  },
  {
    id: 'chat-2',
    name: 'Kieran Park',
    lastMessage: 'See you at the show & tell tonight!',
    time: 'Yesterday',
    unread: 0,
    avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80',
    contextCard: 'Design + making chat',
    messages: [
      { id: 'm4', sender: 'them', text: 'Hey Maya, loved your portfolio preview.', time: 'Yesterday' },
      { id: 'm5', sender: 'me', text: 'Thanks Kieran! Working on some new UI tokens.', time: 'Yesterday' },
      { id: 'm6', sender: 'them', text: 'See you at the show & tell tonight!', time: 'Yesterday' }
    ]
  },
  {
    id: 'chat-3',
    name: 'Julian Thorne',
    lastMessage: 'Bringing an extra acoustic guitar for you!',
    time: '2 days ago',
    unread: 0,
    avatar: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&auto=format&fit=crop&q=80',
    contextCard: 'Sunset Jam Session',
    messages: [
      { id: 'm7', sender: 'them', text: 'Bringing an extra acoustic guitar for you!', time: '2 days ago' }
    ]
  }
];

export default function App() {
  // Application Screen Flow: 'onboarding' | 'profile-setup' | 'main'
  const [currentScreen, setCurrentScreen] = useState('onboarding');
  const [activeTab, setActiveTab] = useState('pulse'); // 'pulse' | 'hubs' | 'inbox' | 'me'

  // User Profile State
  const [userProfile, setUserProfile] = useState({
    name: 'Maya Lin',
    campus: CAMPUSES[0],
    email: 'maya@northstar.edu',
    course: 'Computer Science & HCI',
    gradYear: '2027',
    bio: 'Building small tools for curious minds. Passionate about generative UI and ambient computing.',
    interests: ['Coding', 'Design', 'Photography', 'Startups'],
    lookingFor: 'Study partners & side project collaborators',
    avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80'
  });

  // App Core Data States
  const [posts, setPosts] = useState(INITIAL_POSTS);
  const [hubs, setHubs] = useState(INITIAL_HUBS);
  const [chats, setChats] = useState(INITIAL_CHATS);
  const [activeChatId, setActiveChatId] = useState(null);

  // Modals & Active Action States
  const [showCampusModal, setShowCampusModal] = useState(false);
  const [showInfoModal, setShowInfoModal] = useState(false);
  const [showNewPostModal, setShowNewPostModal] = useState(false);
  const [showCreateHubModal, setShowCreateHubModal] = useState(false);
  const [showEditProfileModal, setShowEditProfileModal] = useState(false);
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [activePostForComments, setActivePostForComments] = useState(null);

  // New Post State
  const [newPostContent, setNewPostContent] = useState('');
  const [newPostCategory, setNewPostCategory] = useState('Design + making');
  const [newPostImage, setNewPostImage] = useState('');

  // New Hub State
  const [newHubName, setNewHubName] = useState('');
  const [newHubCategory, setNewHubCategory] = useState('Tech');
  const [newHubDesc, setNewHubDesc] = useState('');

  // Comment Input State
  const [commentText, setCommentText] = useState('');

  // Chat Input State
  const [chatInput, setChatInput] = useState('');

  // Search & Filter
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedHubCategory, setSelectedHubCategory] = useState('All');

  // Local Storage Sync
  useEffect(() => {
    const savedProfile = localStorage.getItem('vibe_user_profile');
    const savedScreen = localStorage.getItem('vibe_current_screen');
    if (savedProfile) {
      try {
        setUserProfile(JSON.parse(savedProfile));
      } catch (e) {
        console.error(e);
      }
    }
    if (savedScreen) {
      setCurrentScreen(savedScreen);
    }
  }, []);

  const saveProfileAndProceed = (profileData) => {
    setUserProfile(profileData);
    localStorage.setItem('vibe_user_profile', JSON.stringify(profileData));
    setCurrentScreen('main');
    localStorage.setItem('vibe_current_screen', 'main');
  };

  return (
    <div className="min-h-screen bg-[#0D0B14] text-[#F7F3FF] font-['Inter',sans-serif] flex justify-center items-center p-0 sm:p-4 selection:bg-[#C7ADF5] selection:text-[#0D0B14]">
      {/* Device frame / App shell */}
      <div className="w-full sm:max-w-[440px] h-screen sm:h-[92vh] sm:rounded-[40px] bg-[#0D0B14] sm:border sm:border-[rgba(255,255,255,0.13)] sm:shadow-[0_25px_60px_-15px_rgba(0,0,0,0.9),0_0_40px_rgba(199,173,245,0.08)] flex flex-col relative overflow-hidden">
        
        {/* Ambient background glows */}
        <div className="absolute top-[-10%] left-[-20%] w-[300px] h-[300px] rounded-full bg-[#8061AD] opacity-20 blur-[90px] pointer-events-none"></div>
        <div className="absolute bottom-[-10%] right-[-20%] w-[300px] h-[300px] rounded-full bg-[#C8F36A] opacity-10 blur-[100px] pointer-events-none"></div>

        {/* SCREEN FLOW */}
        {currentScreen === 'onboarding' && (
          <OnboardingScreen 
            userProfile={userProfile} 
            setUserProfile={setUserProfile}
            onProceed={() => setCurrentScreen('profile-setup')}
            showCampusModal={showCampusModal}
            setShowCampusModal={setShowCampusModal}
          />
        )}

        {currentScreen === 'profile-setup' && (
          <ProfileSetupScreen 
            userProfile={userProfile}
            setUserProfile={setUserProfile}
            onComplete={saveProfileAndProceed}
          />
        )}

        {currentScreen === 'main' && (
          <div className="flex-1 flex flex-col h-full overflow-hidden relative">
            
            {/* MAIN APP TAB CONTENT */}
            <div className="flex-1 overflow-y-auto pb-24 scrollbar-none">
              {activeTab === 'pulse' && (
                <PulseFeed 
                  userProfile={userProfile}
                  posts={posts}
                  setPosts={setPosts}
                  setShowInfoModal={setShowInfoModal}
                  setShowNewPostModal={setShowNewPostModal}
                  setActivePostForComments={setActivePostForComments}
                  openChatWith={(name) => {
                    setActiveTab('inbox');
                    const existing = chats.find(c => c.name === name);
                    if (existing) {
                      setActiveChatId(existing.id);
                    } else {
                      const newChat = {
                        id: 'chat-' + Date.now(),
                        name: name,
                        lastMessage: 'Started a conversation',
                        time: 'Just now',
                        unread: 0,
                        avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80',
                        contextCard: 'Direct Campus Connect',
                        messages: [{ id: 'm-init', sender: 'them', text: `Hey ${userProfile.name}! Saw your post on Pulse.`, time: 'Just now' }]
                      };
                      setChats([newChat, ...chats]);
                      setActiveChatId(newChat.id);
                    }
                  }}
                />
              )}

              {activeTab === 'hubs' && (
                <HubsScreen 
                  hubs={hubs}
                  setHubs={setHubs}
                  searchQuery={searchQuery}
                  setSearchQuery={setSearchQuery}
                  selectedHubCategory={selectedHubCategory}
                  setSelectedHubCategory={setSelectedHubCategory}
                  setShowCreateHubModal={setShowCreateHubModal}
                />
              )}

              {activeTab === 'inbox' && (
                <InboxScreen 
                  chats={chats}
                  setChats={setChats}
                  activeChatId={activeChatId}
                  setActiveChatId={setActiveChatId}
                  chatInput={chatInput}
                  setChatInput={setChatInput}
                />
              )}

              {activeTab === 'me' && (
                <MeScreen 
                  userProfile={userProfile}
                  posts={posts.filter(p => p.author === userProfile.name)}
                  hubs={hubs.filter(h => h.joined)}
                  setShowEditProfileModal={setShowEditProfileModal}
                  setShowSettingsModal={setShowSettingsModal}
                  onRestartOnboarding={() => setCurrentScreen('onboarding')}
                />
              )}
            </div>

            {/* FLOATING ACTION PLUS BUTTON */}
            {activeTab === 'pulse' && (
              <button 
                onClick={() => setShowNewPostModal(true)}
                className="absolute bottom-20 right-6 w-14 h-14 rounded-full bg-gradient-to-tr from-[#8061AD] to-[#C7ADF5] text-[#0D0B14] flex items-center justify-center shadow-[0_10px_25px_rgba(199,173,245,0.4)] hover:scale-105 active:scale-95 transition-all z-20"
                title="Create Post"
              >
                <Plus className="w-7 h-7 stroke-[2.5]" />
              </button>
            )}

            {/* FLOATING BOTTOM NAVIGATION BAR */}
            <nav className="absolute bottom-0 left-0 right-0 h-18 bg-[#191622]/90 backdrop-blur-md border-t border-[rgba(255,255,255,0.1)] px-4 flex items-center justify-around z-30">
              <NavButton 
                active={activeTab === 'pulse'} 
                onClick={() => { setActiveTab('pulse'); setActiveChatId(null); }} 
                icon={<Compass className="w-6 h-6" />} 
                label="Pulse" 
              />
              <NavButton 
                active={activeTab === 'hubs'} 
                onClick={() => { setActiveTab('hubs'); setActiveChatId(null); }} 
                icon={<Users className="w-6 h-6" />} 
                label="Hubs" 
              />
              <NavButton 
                active={activeTab === 'inbox'} 
                onClick={() => setActiveTab('inbox')} 
                icon={<MessageSquare className="w-6 h-6" />} 
                label="Inbox" 
                badge={chats.reduce((acc, c) => acc + c.unread, 0)}
              />
              <NavButton 
                active={activeTab === 'me'} 
                onClick={() => { setActiveTab('me'); setActiveChatId(null); }} 
                icon={<User className="w-6 h-6" />} 
                label="Me" 
              />
            </nav>

          </div>
        )}

        {/* --- MODAL LAYER --- */}
        {showCampusModal && (
          <CampusSelectionModal 
            campuses={CAMPUSES}
            currentCampus={userProfile.campus}
            onSelect={(campus) => {
              setUserProfile(prev => ({ ...prev, campus, email: `maya@${campus.domain}` }));
              setShowCampusModal(false);
            }}
            onClose={() => setShowCampusModal(false)}
          />
        )}

        {showInfoModal && (
          <InfoModal onClose={() => setShowInfoModal(false)} />
        )}

        {showNewPostModal && (
          <NewPostModal 
            newPostContent={newPostContent}
            setNewPostContent={setNewPostContent}
            newPostCategory={newPostCategory}
            setNewPostCategory={setNewPostCategory}
            newPostImage={newPostImage}
            setNewPostImage={setNewPostImage}
            userProfile={userProfile}
            onClose={() => setShowNewPostModal(false)}
            onSubmit={(newPost) => {
              setPosts([newPost, ...posts]);
              setShowNewPostModal(false);
              setNewPostContent('');
              setNewPostImage('');
            }}
          />
        )}

        {showCreateHubModal && (
          <CreateHubModal 
            newHubName={newHubName}
            setNewHubName={setNewHubName}
            newHubCategory={newHubCategory}
            setNewHubCategory={setNewHubCategory}
            newHubDesc={newHubDesc}
            setNewHubDesc={setNewHubDesc}
            onClose={() => setShowCreateHubModal(false)}
            onSubmit={(hub) => {
              setHubs([hub, ...hubs]);
              setShowCreateHubModal(false);
              setNewHubName('');
              setNewHubDesc('');
            }}
          />
        )}

        {activePostForComments && (
          <CommentsModal 
            post={activePostForComments}
            onClose={() => setActivePostForComments(null)}
            commentText={commentText}
            setCommentText={setCommentText}
            onAddComment={(postId, text) => {
              const newComment = { id: 'c-' + Date.now(), author: userProfile.name, text, time: 'Just now' };
              setPosts(posts.map(p => p.id === postId ? { ...p, comments: [...p.comments, newComment], commentsCount: p.commentsCount + 1 } : p));
              setActivePostForComments(prev => ({ ...prev, comments: [...prev.comments, newComment], commentsCount: prev.commentsCount + 1 }));
              setCommentText('');
            }}
          />
        )}

        {showEditProfileModal && (
          <EditProfileModal 
            userProfile={userProfile}
            setUserProfile={setUserProfile}
            onClose={() => setShowEditProfileModal(false)}
          />
        )}

        {showSettingsModal && (
          <SettingsModal 
            onClose={() => setShowSettingsModal(false)}
            onResetData={() => {
              localStorage.clear();
              window.location.reload();
            }}
          />
        )}

      </div>
    </div>
  );
}

// --- SUB-COMPONENTS & SCREENS ---

function NavButton({ active, onClick, icon, label, badge }) {
  return (
    <button 
      onClick={onClick}
      className={`flex flex-col items-center justify-center py-1 px-3 relative transition-all duration-200 ${active ? 'text-[#C7ADF5]' : 'text-[#B9B1C8] hover:text-[#F7F3FF]'}`}
    >
      <div className={`p-1.5 rounded-xl transition-all ${active ? 'bg-[#8061AD]/20 shadow-[0_0_15px_rgba(199,173,245,0.3)]' : ''}`}>
        {icon}
      </div>
      <span className="text-[11px] font-medium mt-0.5 tracking-tight">{label}</span>
      {badge > 0 && (
        <span className="absolute top-0 right-2 bg-[#C8F36A] text-[#0D0B14] text-[10px] font-bold px-1.5 py-0.2 rounded-full shadow">
          {badge}
        </span>
      )}
    </button>
  );
}

function OnboardingScreen({ userProfile, setUserProfile, onProceed, showCampusModal, setShowCampusModal }) {
  const [emailInput, setEmailInput] = useState(userProfile.email);
  const [errorMsg, setErrorMsg] = useState('');

  const handleCheckEdu = () => {
    if (!emailInput.includes('@')) {
      setErrorMsg('Please enter a valid campus email address');
      return;
    }
    setErrorMsg('');
    setUserProfile(prev => ({ ...prev, email: emailInput }));
    onProceed();
  };

  return (
    <div className="flex-1 flex flex-col justify-between p-6 sm:p-8 overflow-y-auto">
      <div>
        {/* Logo & Top Header */}
        <div className="flex items-center justify-between mb-8">
          <div className="flex items-center space-x-2.5">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-[#8061AD] to-[#C7ADF5] flex items-center justify-center shadow-[0_0_20px_rgba(199,173,245,0.4)]">
              <Sparkles className="w-5 h-5 text-[#0D0B14]" />
            </div>
            <span className="text-xl font-bold tracking-wider text-[#F7F3FF]">VIBE</span>
          </div>
          <span className="text-xs text-[#C8F36A] bg-[#C8F36A]/10 px-3 py-1 rounded-full border border-[#C8F36A]/20">
            Secure Demo
          </span>
        </div>

        {/* Informational Banner */}
        <div className="bg-[#191622] border border-[rgba(255,255,255,0.1)] rounded-2xl p-3.5 mb-8 text-xs text-[#B9B1C8] flex items-start space-x-3 shadow-inner">
          <Shield className="w-4 h-4 text-[#C7ADF5] shrink-0 mt-0.5" />
          <p>Preview only. Verification, secure anonymity and moderation are simulated.</p>
        </div>

        {/* Headlines */}
        <div className="space-y-3 mb-8">
          <p className="text-xs font-semibold uppercase tracking-widest text-[#C7ADF5]">A campus of small hellos.</p>
          <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-[#F7F3FF] leading-tight">
            Find your people, a little at a time.
          </h1>
          <p className="text-sm text-[#B9B1C8] leading-relaxed">
            Start with your campus and what you care about.
          </p>
        </div>

        {/* Campus Card */}
        <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.13)] rounded-3xl p-5 mb-6 shadow-xl relative overflow-hidden group">
          <div className="absolute top-0 right-0 w-32 h-32 bg-[#8061AD]/10 rounded-full blur-2xl pointer-events-none"></div>
          
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center space-x-2 text-xs font-medium text-[#B9B1C8] uppercase tracking-wider">
              <MapPin className="w-3.5 h-3.5 text-[#C8F36A]" />
              <span>Sample Campus</span>
            </div>
            <button 
              onClick={() => setShowCampusModal(true)}
              className="text-xs text-[#C7ADF5] hover:text-white font-medium bg-[#191622] px-3 py-1.5 rounded-xl border border-[rgba(255,255,255,0.1)] transition hover:bg-[#8061AD]/20"
            >
              Change campus
            </button>
          </div>

          <h3 className="text-lg font-bold text-[#F7F3FF] mb-1">{userProfile.campus.name}</h3>
          <p className="text-xs text-[#B9B1C8] mb-5">{userProfile.campus.location} · {userProfile.campus.domain}</p>

          <div className="space-y-2">
            <label className="text-xs font-medium text-[#B9B1C8]">Campus email address</label>
            <input 
              type="email"
              value={emailInput}
              onChange={(e) => setEmailInput(e.target.value)}
              placeholder="maya@northstar.edu"
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-3 text-sm text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5] transition"
            />
            {errorMsg && <p className="text-xs text-rose-400 mt-1">{errorMsg}</p>}
          </div>

          <p className="text-[11px] text-[#B9B1C8]/70 mt-3">No real verification is sent.</p>
        </div>
      </div>

      {/* Primary Action Button */}
      <div>
        <button 
          onClick={handleCheckEdu}
          className="w-full py-4 rounded-2xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-sm tracking-wide shadow-[0_10px_30px_rgba(199,173,245,0.3)] hover:opacity-95 active:scale-[0.99] transition flex items-center justify-center space-x-2"
        >
          <span>Check .edu</span>
          <ChevronRight className="w-4 h-4 stroke-[3]" />
        </button>
      </div>
    </div>
  );
}

function ProfileSetupScreen({ userProfile, setUserProfile, onComplete }) {
  const [fullName, setFullName] = useState(userProfile.name);
  const [course, setCourse] = useState(userProfile.course);
  const [gradYear, setGradYear] = useState(userProfile.gradYear);
  const [bio, setBio] = useState(userProfile.bio);
  const [selectedInterests, setSelectedInterests] = useState(userProfile.interests);
  const [lookingFor, setLookingFor] = useState(userProfile.lookingFor);

  const toggleInterest = (interest) => {
    if (selectedInterests.includes(interest)) {
      setSelectedInterests(selectedInterests.filter(i => i !== interest));
    } else {
      if (selectedInterests.length >= 6) return;
      setSelectedInterests([...selectedInterests, interest]);
    }
  };

  const handleFinishSetup = (e) => {
    e.preventDefault();
    const updated = {
      ...userProfile,
      name: fullName || 'Student',
      course: course || 'Undeclared',
      gradYear: gradYear || '2027',
      bio: bio || 'Exploring campus life.',
      interests: selectedInterests.length > 0 ? selectedInterests : ['Coding', 'Design'],
      lookingFor
    };
    onComplete(updated);
  };

  return (
    <div className="flex-1 flex flex-col justify-between p-6 sm:p-8 overflow-y-auto">
      <div className="space-y-6">
        <div>
          <h2 className="text-2xl font-extrabold text-[#F7F3FF] tracking-tight">Your campus card</h2>
          <p className="text-xs text-[#B9B1C8] mt-1">Customize how fellow students see you on Vibe.</p>
        </div>

        {/* Avatar Setup */}
        <div className="flex items-center space-x-4 bg-[#211E2B] p-4 rounded-2xl border border-[rgba(255,255,255,0.1)]">
          <div className="relative">
            <img 
              src={userProfile.avatar} 
              alt="Avatar" 
              className="w-16 h-16 rounded-2xl object-cover border-2 border-[#C7ADF5]"
              onError={(e) => { e.target.src = 'https://placehold.co/150x150/211E2B/C7ADF5?text=Avatar'; }}
            />
            <div className="absolute -bottom-1 -right-1 bg-[#C8F36A] text-[#0D0B14] p-1 rounded-full shadow">
              <Camera className="w-3.5 h-3.5" />
            </div>
          </div>
          <div>
            <h4 className="text-sm font-semibold text-[#F7F3FF]">{fullName || 'Student'}</h4>
            <p className="text-xs text-[#B9B1C8]">{userProfile.campus.name}</p>
            <button 
              type="button"
              onClick={() => {
                const sampleAvatars = [
                  'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80',
                  'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&auto=format&fit=crop&q=80',
                  'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150&auto=format&fit=crop&q=80',
                  'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150&auto=format&fit=crop&q=80'
                ];
                const randomAv = sampleAvatars[Math.floor(Math.random() * sampleAvatars.length)];
                setUserProfile(prev => ({ ...prev, avatar: randomAv }));
              }}
              className="text-[11px] text-[#C7ADF5] underline mt-1 hover:text-white"
            >
              Shuffle avatar
            </button>
          </div>
        </div>

        {/* Profile Details Form */}
        <form onSubmit={handleFinishSetup} className="space-y-4">
          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Full Name</label>
            <input 
              type="text"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-2.5 text-sm text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5]"
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Course / Department</label>
              <input 
                type="text"
                value={course}
                onChange={(e) => setCourse(e.target.value)}
                className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-2.5 text-sm text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5]"
                required
              />
            </div>
            <div>
              <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Graduation Year</label>
              <input 
                type="text"
                value={gradYear}
                onChange={(e) => setGradYear(e.target.value)}
                className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-2.5 text-sm text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5]"
                required
              />
            </div>
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Short Bio</label>
            <textarea 
              rows="2"
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-2.5 text-sm text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5] resize-none"
            />
          </div>

          <div>
            <div className="flex justify-between items-center mb-1">
              <label className="text-xs font-medium text-[#B9B1C8]">Select Interests (Max 6)</label>
              <span className="text-[10px] text-[#C8F36A]">{selectedInterests.length}/6 selected</span>
            </div>
            <div className="flex flex-wrap gap-2 pt-1">
              {INTEREST_OPTIONS.map(interest => {
                const isSelected = selectedInterests.includes(interest);
                return (
                  <button
                    key={interest}
                    type="button"
                    onClick={() => toggleInterest(interest)}
                    className={`text-xs px-3 py-1.5 rounded-full transition-all border ${isSelected ? 'bg-[#C7ADF5] text-[#0D0B14] font-semibold border-[#C7ADF5] shadow-[0_0_10px_rgba(199,173,245,0.4)]' : 'bg-[#191622] text-[#B9B1C8] border-[rgba(255,255,255,0.1)] hover:border-[#C7ADF5]/50'}`}
                  >
                    {interest}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">What are you looking for?</label>
            <input 
              type="text"
              value={lookingFor}
              onChange={(e) => setLookingFor(e.target.value)}
              placeholder="e.g. Study partners & side project collaborators"
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-4 py-2.5 text-sm text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5]"
            />
          </div>

          <div className="pt-4">
            <button 
              type="submit"
              className="w-full py-4 rounded-2xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-sm tracking-wide shadow-[0_10px_30px_rgba(199,173,245,0.3)] hover:opacity-95 active:scale-[0.99] transition flex items-center justify-center space-x-2"
            >
              <span>Continue to Vibe</span>
              <ChevronRight className="w-4 h-4 stroke-[3]" />
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function PulseFeed({ userProfile, posts, setPosts, setShowInfoModal, setShowNewPostModal, setActivePostForComments, openChatWith }) {
  const [filterCategory, setFilterCategory] = useState('All');

  const categories = ['All', 'Design + making', 'Study Together', 'Music', 'Tech'];

  const filteredPosts = filterCategory === 'All' 
    ? posts 
    : posts.filter(p => p.category.toLowerCase().includes(filterCategory.toLowerCase()));

  const handleLike = (postId) => {
    setPosts(posts.map(p => {
      if (p.id === postId) {
        const liked = !p.liked;
        return { ...p, liked, likes: liked ? p.likes + 1 : p.likes - 1 };
      }
      return p;
    }));
  };

  return (
    <div className="p-4 sm:p-6 space-y-6">
      {/* Top Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center space-x-3">
          <img 
            src={userProfile.avatar} 
            alt="User avatar" 
            className="w-10 h-10 rounded-full object-cover border border-[#C7ADF5]"
            onError={(e) => { e.target.src = 'https://placehold.co/150x150/211E2B/C7ADF5?text=User'; }}
          />
          <div>
            <div className="flex items-center space-x-1.5">
              <span className="text-xs font-bold tracking-wider text-[#C7ADF5]">VIBE</span>
              <span className="text-[10px] text-[#B9B1C8]">· {userProfile.name}</span>
            </div>
            <h2 className="text-base font-bold text-[#F7F3FF]">Pulse</h2>
          </div>
        </div>
        <button 
          onClick={() => setShowInfoModal(true)}
          className="w-9 h-9 rounded-xl bg-[#211E2B] border border-[rgba(255,255,255,0.1)] flex items-center justify-center text-[#B9B1C8] hover:text-[#F7F3FF] transition"
        >
          <Info className="w-4 h-4" />
        </button>
      </div>

      {/* Campus Status Banner */}
      <div className="bg-gradient-to-r from-[#211E2B] to-[#191622] border border-[rgba(255,255,255,0.12)] rounded-2xl p-4 shadow-lg relative overflow-hidden">
        <div className="absolute right-[-10px] bottom-[-10px] opacity-10 pointer-events-none">
          <Sparkles className="w-24 h-24 text-[#C8F36A]" />
        </div>
        <span className="text-[10px] font-semibold uppercase tracking-wider text-[#C8F36A] bg-[#C8F36A]/10 px-2 py-0.5 rounded-md">
          Happening near you
        </span>
        <h3 className="text-sm font-semibold text-[#F7F3FF] mt-1.5">{userProfile.campus.name} · from your interests</h3>
        <p className="text-xs text-[#B9B1C8] mt-0.5">32 students active in your classes & hubs right now.</p>
      </div>

      {/* Category Filters */}
      <div className="flex space-x-2 overflow-x-auto pb-1 scrollbar-none">
        {categories.map(cat => (
          <button
            key={cat}
            onClick={() => setFilterCategory(cat)}
            className={`text-xs px-3.5 py-1.5 rounded-full whitespace-nowrap transition border ${filterCategory === cat ? 'bg-[#C7ADF5] text-[#0D0B14] font-semibold border-[#C7ADF5]' : 'bg-[#211E2B] text-[#B9B1C8] border-[rgba(255,255,255,0.08)] hover:border-[#C7ADF5]/40'}`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* Social Posts Feed */}
      <div className="space-y-4">
        {filteredPosts.map(post => (
          <div key={post.id} className="bg-[#211E2B] border border-[rgba(255,255,255,0.12)] rounded-3xl p-5 shadow-xl space-y-4 transition hover:border-[#C7ADF5]/30">
            
            {/* Header */}
            <div className="flex items-center justify-between">
              <div className="flex items-center space-x-3">
                <img 
                  src={post.avatar} 
                  alt={post.author} 
                  className="w-10 h-10 rounded-full object-cover border border-[rgba(255,255,255,0.15)]"
                  onError={(e) => { e.target.src = 'https://placehold.co/150x150/211E2B/C7ADF5?text=Author'; }}
                />
                <div>
                  <h4 className="text-sm font-semibold text-[#F7F3FF]">{post.author}</h4>
                  <div className="flex items-center space-x-2 text-[11px] text-[#B9B1C8]">
                    <span>{post.time}</span>
                    <span>·</span>
                    <span className="text-[#C7ADF5] font-medium">{post.category}</span>
                  </div>
                </div>
              </div>
              <button className="text-[#B9B1C8] hover:text-[#F7F3FF] p-1">
                <MoreVertical className="w-4 h-4" />
              </button>
            </div>

            {/* Content */}
            <p className="text-sm text-[#F7F3FF]/90 leading-relaxed font-normal">
              {post.content}
            </p>

            {/* Optional Attached Media */}
            {post.image && (
              <div className="relative rounded-2xl overflow-hidden group">
                <img 
                  src={post.image} 
                  alt="Post media" 
                  className="w-full h-52 object-cover group-hover:scale-105 transition duration-500"
                  onError={(e) => { e.target.src = 'https://placehold.co/600x300/191622/C7ADF5?text=Image'; }}
                />
                {post.imageCaption && (
                  <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-[#0D0B14]/90 via-[#0D0B14]/40 to-transparent p-3 pt-6">
                    <p className="text-xs font-semibold text-[#F7F3FF] flex items-center space-x-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-[#C8F36A]" />
                      <span>{post.imageCaption}</span>
                    </p>
                  </div>
                )}
              </div>
            )}

            {/* Interactive Actions */}
            <div className="flex items-center justify-between pt-2 border-t border-[rgba(255,255,255,0.08)]">
              <div className="flex items-center space-x-4">
                <button 
                  onClick={() => handleLike(post.id)}
                  className={`flex items-center space-x-1.5 text-xs font-medium transition ${post.liked ? 'text-rose-400' : 'text-[#B9B1C8] hover:text-[#F7F3FF]'}`}
                >
                  <Heart className={`w-4 h-4 ${post.liked ? 'fill-rose-400' : ''}`} />
                  <span>{post.likes}</span>
                </button>
                <button 
                  onClick={() => setActivePostForComments(post)}
                  className="flex items-center space-x-1.5 text-xs font-medium text-[#B9B1C8] hover:text-[#F7F3FF] transition"
                >
                  <MessageCircle className="w-4 h-4" />
                  <span>{post.commentsCount}</span>
                </button>
              </div>

              <button 
                onClick={() => openChatWith(post.author)}
                className="flex items-center space-x-1.5 bg-[#191622] hover:bg-[#8061AD]/20 text-[#C7ADF5] text-xs font-medium px-3 py-1.5 rounded-xl border border-[rgba(255,255,255,0.1)] transition"
              >
                <MessageSquare className="w-3.5 h-3.5" />
                <span>Message</span>
              </button>
            </div>

          </div>
        ))}
      </div>
    </div>
  );
}

function HubsScreen({ hubs, setHubs, searchQuery, setSearchQuery, selectedHubCategory, setSelectedHubCategory, setShowCreateHubModal }) {
  const categories = ['All', 'Tech', 'Sports', 'Arts', 'Social', 'Academic'];

  const filteredHubs = hubs.filter(hub => {
    const matchesSearch = hub.name.toLowerCase().includes(searchQuery.toLowerCase()) || hub.description.toLowerCase().includes(searchQuery.toLowerCase());
    const matchesCategory = selectedHubCategory === 'All' || hub.category === selectedHubCategory;
    return matchesSearch && matchesCategory;
  });

  const toggleJoinHub = (id) => {
    setHubs(hubs.map(h => h.id === id ? { ...h, joined: !h.joined, members: h.joined ? h.members - 1 : h.members + 1 } : h));
  };

  return (
    <div className="p-4 sm:p-6 space-y-6">
      {/* Header */}
      <div className="flex justify-between items-center">
        <div>
          <h2 className="text-xl font-extrabold text-[#F7F3FF]">Campus Hubs</h2>
          <p className="text-xs text-[#B9B1C8] mt-0.5">Discover student communities and interest circles.</p>
        </div>
        <button 
          onClick={() => setShowCreateHubModal(true)}
          className="text-xs bg-[#C7ADF5] text-[#0D0B14] font-bold px-3 py-2 rounded-xl flex items-center space-x-1 shadow"
        >
          <Plus className="w-3.5 h-3.5" />
          <span>New Hub</span>
        </button>
      </div>

      {/* Search Input */}
      <div className="relative">
        <Search className="absolute left-3.5 top-3 w-4 h-4 text-[#B9B1C8]" />
        <input 
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Search coding clubs, gym buddies, etc..."
          className="w-full bg-[#211E2B] border border-[rgba(255,255,255,0.12)] rounded-2xl pl-10 pr-4 py-2.5 text-sm text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5]"
        />
      </div>

      {/* Category Pills */}
      <div className="flex space-x-2 overflow-x-auto pb-1 scrollbar-none">
        {categories.map(cat => (
          <button
            key={cat}
            onClick={() => setSelectedHubCategory(cat)}
            className={`text-xs px-3.5 py-1.5 rounded-full whitespace-nowrap transition border ${selectedHubCategory === cat ? 'bg-[#C7ADF5] text-[#0D0B14] font-semibold border-[#C7ADF5]' : 'bg-[#211E2B] text-[#B9B1C8] border-[rgba(255,255,255,0.08)] hover:border-[#C7ADF5]/40'}`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* Communities Grid */}
      <div className="space-y-4">
        {filteredHubs.map(hub => (
          <div key={hub.id} className="bg-[#211E2B] border border-[rgba(255,255,255,0.12)] rounded-3xl p-4 sm:p-5 shadow-xl flex items-center justify-between space-x-4">
            <div className="flex items-start space-x-3.5">
              <div className="relative w-14 h-14 rounded-2xl overflow-hidden shrink-0 border border-[rgba(255,255,255,0.15)]">
                <img 
                  src={hub.image} 
                  alt={hub.name} 
                  className="w-full h-full object-cover"
                  onError={(e) => { e.target.src = 'https://placehold.co/150x150/191622/C7ADF5?text=Hub'; }}
                />
                <div className="absolute inset-0 bg-[#0D0B14]/30 flex items-center justify-center text-xl">
                  {hub.icon}
                </div>
              </div>
              <div className="space-y-1">
                <div className="flex items-center space-x-2">
                  <h4 className="text-sm font-bold text-[#F7F3FF]">{hub.name}</h4>
                  <span className="text-[10px] bg-[#191622] text-[#C7ADF5] px-2 py-0.5 rounded-full border border-[rgba(255,255,255,0.08)]">{hub.category}</span>
                </div>
                <p className="text-xs text-[#B9B1C8] line-clamp-2 leading-relaxed">{hub.description}</p>
                <p className="text-[11px] text-[#B9B1C8]/70 font-medium">{hub.members} students enrolled</p>
              </div>
            </div>

            <button
              onClick={() => toggleJoinHub(hub.id)}
              className={`px-4 py-2 rounded-xl text-xs font-bold transition shrink-0 ${hub.joined ? 'bg-[#191622] text-[#C7ADF5] border border-[#C7ADF5]/30 hover:bg-rose-500/10 hover:text-rose-400 hover:border-rose-400/30' : 'bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] shadow-[0_4px_15px_rgba(199,173,245,0.3)]'}`}
            >
              {hub.joined ? 'Joined' : 'Join'}
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

function InboxScreen({ chats, setChats, activeChatId, setActiveChatId, chatInput, setChatInput }) {
  const activeChat = chats.find(c => c.id === activeChatId);

  const handleSendMessage = (e) => {
    e.preventDefault();
    if (!chatInput.trim() || !activeChat) return;

    const newMsg = {
      id: 'msg-' + Date.now(),
      sender: 'me',
      text: chatInput,
      time: 'Just now'
    };

    const updatedChats = chats.map(c => {
      if (c.id === activeChat.id) {
        return {
          ...c,
          lastMessage: chatInput,
          time: 'Just now',
          messages: [...c.messages, newMsg]
        };
      }
      return c;
    });

    setChats(updatedChats);
    setChatInput('');

    // Optional simulated reply
    setTimeout(() => {
      const autoReplies = [
        "Sounds like a plan!",
        "Awesome, see you around campus!",
        "Cool! I'll ping you on Vibe later.",
        "Got it, thanks!"
      ];
      const randomReply = autoReplies[Math.floor(Math.random() * autoReplies.length)];
      setChats(prev => prev.map(c => {
        if (c.id === activeChat.id) {
          return {
            ...c,
            lastMessage: randomReply,
            time: 'Just now',
            messages: [...c.messages, { id: 'reply-' + Date.now(), sender: 'them', text: randomReply, time: 'Just now' }]
          };
        }
        return c;
      }));
    }, 1500);
  };

  if (activeChat) {
    return (
      <div className="flex-1 flex flex-col h-full bg-[#0D0B14]">
        {/* Chat Header */}
        <div className="p-4 bg-[#191622]/90 backdrop-blur-md border-b border-[rgba(255,255,255,0.1)] flex items-center justify-between">
          <div className="flex items-center space-x-3">
            <button 
              onClick={() => setActiveChatId(null)}
              className="text-[#B9B1C8] hover:text-[#F7F3FF] p-1"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <img 
              src={activeChat.avatar} 
              alt={activeChat.name} 
              className="w-9 h-9 rounded-full object-cover border border-[#C7ADF5]"
              onError={(e) => { e.target.src = 'https://placehold.co/150x150/211E2B/C7ADF5?text=Chat'; }}
            />
            <div>
              <h4 className="text-sm font-bold text-[#F7F3FF]">{activeChat.name}</h4>
              <p className="text-[10px] text-[#C8F36A] flex items-center space-x-1">
                <span className="w-1.5 h-1.5 rounded-full bg-[#C8F36A] inline-block"></span>
                <span>Active on campus</span>
              </p>
            </div>
          </div>
          <button className="text-[#B9B1C8] hover:text-[#F7F3FF] p-1">
            <MoreVertical className="w-5 h-5" />
          </button>
        </div>

        {/* Conversation Context Tag */}
        <div className="p-4">
          <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.1)] rounded-2xl p-3 text-center text-xs text-[#B9B1C8] shadow-inner">
            <span>{activeChat.contextCard}</span>
          </div>
        </div>

        {/* Messages */}
        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          {activeChat.messages.map(msg => {
            const isMe = msg.sender === 'me';
            return (
              <div key={msg.id} className={`flex flex-col ${isMe ? 'items-end' : 'items-start'}`}>
                <div className={`max-w-[78%] rounded-2xl px-4 py-3 text-sm leading-relaxed shadow-md ${isMe ? 'bg-gradient-to-r from-[#8061AD] to-[#C7ADF5] text-[#0D0B14] rounded-br-none font-medium' : 'bg-[#211E2B] text-[#F7F3FF] border border-[rgba(255,255,255,0.1)] rounded-bl-none'}`}>
                  {msg.text}
                </div>
                <span className="text-[10px] text-[#B9B1C8]/70 mt-1 px-1">{msg.time}</span>
              </div>
            );
          })}
        </div>

        {/* Input Bar */}
        <form onSubmit={handleSendMessage} className="p-3 bg-[#191622] border-t border-[rgba(255,255,255,0.1)] flex items-center space-x-2">
          <input 
            type="text"
            value={chatInput}
            onChange={(e) => setChatInput(e.target.value)}
            placeholder="Type a message..."
            className="flex-1 bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-2xl px-4 py-3 text-sm text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5]"
          />
          <button 
            type="submit"
            className="w-11 h-11 rounded-2xl bg-gradient-to-tr from-[#8061AD] to-[#C7ADF5] text-[#0D0B14] flex items-center justify-center shadow hover:scale-105 transition shrink-0"
          >
            <Send className="w-4 h-4 stroke-[2.5]" />
          </button>
        </form>
      </div>
    );
  }

  return (
    <div className="p-4 sm:p-6 space-y-5">
      <div>
        <h2 className="text-xl font-extrabold text-[#F7F3FF]">Inbox</h2>
        <p className="text-xs text-[#B9B1C8] mt-0.5">Direct messages and study group chats.</p>
      </div>

      <div className="space-y-3">
        {chats.map(chat => (
          <div 
            key={chat.id} 
            onClick={() => {
              setChats(chats.map(c => c.id === chat.id ? { ...c, unread: 0 } : c));
              setActiveChatId(chat.id);
            }}
            className="bg-[#211E2B] border border-[rgba(255,255,255,0.12)] rounded-3xl p-4 shadow-lg flex items-center justify-between cursor-pointer hover:border-[#C7ADF5]/40 transition"
          >
            <div className="flex items-center space-x-3.5">
              <div className="relative">
                <img 
                  src={chat.avatar} 
                  alt={chat.name} 
                  className="w-12 h-12 rounded-2xl object-cover border border-[rgba(255,255,255,0.15)]"
                  onError={(e) => { e.target.src = 'https://placehold.co/150x150/191622/C7ADF5?text=Chat'; }}
                />
                {chat.unread > 0 && (
                  <span className="absolute -top-1 -right-1 bg-[#C8F36A] text-[#0D0B14] text-[10px] font-bold w-5 h-5 rounded-full flex items-center justify-center shadow">
                    {chat.unread}
                  </span>
                )}
              </div>
              <div>
                <h4 className="text-sm font-bold text-[#F7F3FF]">{chat.name}</h4>
                <p className="text-xs text-[#B9B1C8] line-clamp-1 mt-0.5">{chat.lastMessage}</p>
              </div>
            </div>

            <div className="text-right shrink-0">
              <span className="text-[10px] text-[#B9B1C8]/70">{chat.time}</span>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function MeScreen({ userProfile, posts, hubs, setShowEditProfileModal, setShowSettingsModal, onRestartOnboarding }) {
  const [profileTab, setProfileTab] = useState('posts');

  return (
    <div className="p-4 sm:p-6 space-y-6">
      {/* Top Bar */}
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-extrabold text-[#F7F3FF]">My Profile</h2>
        <div className="flex items-center space-x-2">
          <button 
            onClick={() => setShowEditProfileModal(true)}
            className="p-2 rounded-xl bg-[#211E2B] border border-[rgba(255,255,255,0.1)] text-[#B9B1C8] hover:text-[#F7F3FF] transition"
            title="Edit Profile"
          >
            <Edit3 className="w-4 h-4" />
          </button>
          <button 
            onClick={() => setShowSettingsModal(true)}
            className="p-2 rounded-xl bg-[#211E2B] border border-[rgba(255,255,255,0.1)] text-[#B9B1C8] hover:text-[#F7F3FF] transition"
            title="Settings"
          >
            <Settings className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Profile Card */}
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.13)] rounded-3xl p-6 shadow-2xl relative overflow-hidden">
        <div className="absolute top-0 right-0 w-36 h-36 bg-[#8061AD]/15 rounded-full blur-3xl pointer-events-none"></div>
        
        <div className="flex items-center space-x-4 mb-4">
          <img 
            src={userProfile.avatar} 
            alt={userProfile.name} 
            className="w-16 h-16 rounded-2xl object-cover border-2 border-[#C7ADF5] shadow-md"
            onError={(e) => { e.target.src = 'https://placehold.co/150x150/191622/C7ADF5?text=Avatar'; }}
          />
          <div>
            <h3 className="text-lg font-bold text-[#F7F3FF]">{userProfile.name}</h3>
            <p className="text-xs text-[#C7ADF5] font-medium">{userProfile.course} · Class of {userProfile.gradYear}</p>
            <p className="text-[11px] text-[#B9B1C8] mt-0.5">{userProfile.campus.name}</p>
          </div>
        </div>

        <p className="text-xs text-[#F7F3FF]/90 leading-relaxed bg-[#191622] p-3.5 rounded-2xl border border-[rgba(255,255,255,0.08)] mb-4">
          "{userProfile.bio}"
        </p>

        <div className="space-y-1">
          <span className="text-[10px] uppercase font-semibold tracking-wider text-[#C8F36A]">Looking for</span>
          <p className="text-xs text-[#B9B1C8]">{userProfile.lookingFor}</p>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex bg-[#211E2B] p-1 rounded-2xl border border-[rgba(255,255,255,0.1)]">
        <button 
          onClick={() => setProfileTab('posts')}
          className={`flex-1 py-2 text-xs font-semibold rounded-xl transition ${profileTab === 'posts' ? 'bg-[#C7ADF5] text-[#0D0B14] shadow' : 'text-[#B9B1C8] hover:text-[#F7F3FF]'}`}
        >
          My Posts ({posts.length})
        </button>
        <button 
          onClick={() => setProfileTab('interests')}
          className={`flex-1 py-2 text-xs font-semibold rounded-xl transition ${profileTab === 'interests' ? 'bg-[#C7ADF5] text-[#0D0B14] shadow' : 'text-[#B9B1C8] hover:text-[#F7F3FF]'}`}
        >
          Interests ({userProfile.interests.length})
        </button>
        <button 
          onClick={() => setProfileTab('hubs')}
          className={`flex-1 py-2 text-xs font-semibold rounded-xl transition ${profileTab === 'hubs' ? 'bg-[#C7ADF5] text-[#0D0B14] shadow' : 'text-[#B9B1C8] hover:text-[#F7F3FF]'}`}
        >
          Hubs Joined ({hubs.length})
        </button>
      </div>

      {/* Tab Content */}
      <div className="space-y-3">
        {profileTab === 'posts' && (
          posts.length === 0 ? (
            <p className="text-xs text-[#B9B1C8] text-center py-6">You haven't posted anything on Pulse yet.</p>
          ) : (
            posts.map(p => (
              <div key={p.id} className="bg-[#211E2B] border border-[rgba(255,255,255,0.1)] rounded-2xl p-4 space-y-2">
                <div className="flex justify-between items-center text-[10px] text-[#B9B1C8]">
                  <span className="text-[#C7ADF5] font-semibold">{p.category}</span>
                  <span>{p.time}</span>
                </div>
                <p className="text-xs text-[#F7F3FF] line-clamp-2">{p.content}</p>
              </div>
            ))
          )
        )}

        {profileTab === 'interests' && (
          <div className="flex flex-wrap gap-2">
            {userProfile.interests.map(i => (
              <span key={i} className="text-xs bg-[#211E2B] border border-[rgba(255,255,255,0.12)] text-[#F7F3FF] px-3.5 py-2 rounded-xl font-medium">
                ✨ {i}
              </span>
            ))}
          </div>
        )}

        {profileTab === 'hubs' && (
          hubs.map(h => (
            <div key={h.id} className="bg-[#211E2B] border border-[rgba(255,255,255,0.1)] rounded-2xl p-3.5 flex items-center justify-between">
              <div className="flex items-center space-x-3">
                <span className="text-2xl">{h.icon}</span>
                <div>
                  <h4 className="text-xs font-bold text-[#F7F3FF]">{h.name}</h4>
                  <p className="text-[10px] text-[#B9B1C8]">{h.members} members</p>
                </div>
              </div>
              <span className="text-[10px] text-[#C8F36A] bg-[#C8F36A]/10 px-2 py-1 rounded-lg">Joined</span>
            </div>
          ))
        )}
      </div>

      <div className="pt-2">
        <button 
          onClick={onRestartOnboarding}
          className="w-full py-3 rounded-xl bg-[#191622] border border-[rgba(255,255,255,0.1)] text-[#B9B1C8] text-xs font-semibold hover:text-[#F7F3FF]"
        >
          View Campus Onboarding Flow
        </button>
      </div>
    </div>
  );
}

// --- MODAL DIALOGS ---

function CampusSelectionModal({ campuses, currentCampus, onSelect, onClose }) {
  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <h3 className="text-base font-bold text-[#F7F3FF]">Select Your Campus</h3>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-2">
          {campuses.map(campus => (
            <button
              key={campus.id}
              onClick={() => onSelect(campus)}
              className={`w-full text-left p-3.5 rounded-2xl border transition flex items-center justify-between ${currentCampus.id === campus.id ? 'bg-[#8061AD]/20 border-[#C7ADF5] text-[#F7F3FF]' : 'bg-[#191622] border-[rgba(255,255,255,0.08)] text-[#B9B1C8] hover:border-[#C7ADF5]/50'}`}
            >
              <div>
                <h4 className="text-sm font-bold text-[#F7F3FF]">{campus.name}</h4>
                <p className="text-[11px] text-[#B9B1C8]">{campus.location} · {campus.domain}</p>
              </div>
              {currentCampus.id === campus.id && <Check className="w-4 h-4 text-[#C7ADF5]" />}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

function InfoModal({ onClose }) {
  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <div className="flex items-center space-x-2">
            <Sparkles className="w-5 h-5 text-[#C7ADF5]" />
            <h3 className="text-base font-bold text-[#F7F3FF]">About Vibe</h3>
          </div>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <p className="text-xs text-[#B9B1C8] leading-relaxed">
          Vibe is an exclusive campus-based social networking platform designed for students to discover peers, form study groups, join hubs, and share campus moments in a secure, minimal environment.
        </p>

        <div className="bg-[#191622] p-3.5 rounded-2xl border border-[rgba(255,255,255,0.08)] space-y-2">
          <p className="text-[11px] font-semibold text-[#C8F36A]">Preview Mode Active</p>
          <p className="text-[11px] text-[#B9B1C8]">All database storage and student verification are simulated locally in your browser.</p>
        </div>

        <button 
          onClick={onClose}
          className="w-full py-3 rounded-xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-xs shadow"
        >
          Got it
        </button>
      </div>
    </div>
  );
}

function NewPostModal({ newPostContent, setNewPostContent, newPostCategory, setNewPostCategory, newPostImage, setNewPostImage, userProfile, onClose, onSubmit }) {
  const categories = ['Design + making', 'Study Together', 'Music', 'Tech', 'General'];

  const handleFormSubmit = (e) => {
    e.preventDefault();
    if (!newPostContent.trim()) return;

    const post = {
      id: 'post-' + Date.now(),
      author: userProfile.name,
      avatar: userProfile.avatar,
      time: 'Just now',
      category: newPostCategory,
      content: newPostContent,
      image: newPostImage.trim() ? newPostImage : null,
      imageCaption: newPostImage.trim() ? 'Campus moment' : null,
      likes: 0,
      liked: false,
      commentsCount: 0,
      comments: []
    };

    onSubmit(post);
  };

  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <h3 className="text-base font-bold text-[#F7F3FF]">Create Pulse Post</h3>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleFormSubmit} className="space-y-3">
          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Category</label>
            <select 
              value={newPostCategory}
              onChange={(e) => setNewPostCategory(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF] focus:outline-none focus:border-[#C7ADF5]"
            >
              {categories.map(c => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">What's happening?</label>
            <textarea 
              rows="3"
              value={newPostContent}
              onChange={(e) => setNewPostContent(e.target.value)}
              placeholder="Share an update, event, or question with your campus..."
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl p-3 text-xs text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5] resize-none"
              required
            />
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Image URL (Optional)</label>
            <input 
              type="url"
              value={newPostImage}
              onChange={(e) => setNewPostImage(e.target.value)}
              placeholder="https://images.unsplash.com/..."
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5]"
            />
          </div>

          <div className="pt-2">
            <button 
              type="submit"
              className="w-full py-3 rounded-xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-xs shadow hover:opacity-95 transition"
            >
              Publish to Pulse
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function CreateHubModal({ newHubName, setNewHubName, newHubCategory, setNewHubCategory, newHubDesc, setNewHubDesc, onClose, onSubmit }) {
  const categories = ['Tech', 'Sports', 'Arts', 'Social', 'Academic'];

  const handleFormSubmit = (e) => {
    e.preventDefault();
    if (!newHubName.trim()) return;

    const hub = {
      id: 'hub-' + Date.now(),
      name: newHubName,
      category: newHubCategory,
      description: newHubDesc || 'A campus interest group.',
      members: 1,
      joined: true,
      icon: '✨',
      image: 'https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=400&auto=format&fit=crop&q=80'
    };

    onSubmit(hub);
  };

  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <h3 className="text-base font-bold text-[#F7F3FF]">Create Campus Hub</h3>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleFormSubmit} className="space-y-3">
          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Hub Name</label>
            <input 
              type="text"
              value={newHubName}
              onChange={(e) => setNewHubName(e.target.value)}
              placeholder="e.g. AI Researchers Club"
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF]"
              required
            />
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Category</label>
            <select 
              value={newHubCategory}
              onChange={(e) => setNewHubCategory(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF]"
            >
              {categories.map(c => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Description</label>
            <textarea 
              rows="3"
              value={newHubDesc}
              onChange={(e) => setNewHubDesc(e.target.value)}
              placeholder="Describe what your community does..."
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl p-3 text-xs text-[#F7F3FF] resize-none"
            />
          </div>

          <button 
            type="submit"
            className="w-full py-3 rounded-xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-xs shadow"
          >
            Create Hub
          </button>
        </form>
      </div>
    </div>
  );
}

function CommentsModal({ post, onClose, commentText, setCommentText, onAddComment }) {
  const handleSubmit = (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    onAddComment(post.id, commentText);
  };

  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="bg-[#211E2B] border-t sm:border border-[rgba(255,255,255,0.15)] rounded-t-[32px] sm:rounded-3xl p-6 w-full max-w-sm h-[75vh] sm:h-auto shadow-2xl flex flex-col justify-between">
        <div className="flex justify-between items-center mb-4 pb-2 border-b border-[rgba(255,255,255,0.08)]">
          <div>
            <h3 className="text-sm font-bold text-[#F7F3FF]">Comments ({post.commentsCount})</h3>
            <p className="text-[10px] text-[#B9B1C8]">Post by {post.author}</p>
          </div>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Comments Stream */}
        <div className="flex-1 overflow-y-auto space-y-3 mb-4 pr-1">
          {post.comments.length === 0 ? (
            <p className="text-xs text-[#B9B1C8] text-center py-8">No comments yet. Be the first to reply!</p>
          ) : (
            post.comments.map(c => (
              <div key={c.id} className="bg-[#191622] p-3 rounded-2xl border border-[rgba(255,255,255,0.08)] space-y-1">
                <div className="flex justify-between items-center text-[10px]">
                  <span className="font-bold text-[#C7ADF5]">{c.author}</span>
                  <span className="text-[#B9B1C8]/70">{c.time}</span>
                </div>
                <p className="text-xs text-[#F7F3FF]">{c.text}</p>
              </div>
            ))
          )}
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="flex items-center space-x-2 pt-2 border-t border-[rgba(255,255,255,0.08)]">
          <input 
            type="text"
            value={commentText}
            onChange={(e) => setCommentText(e.target.value)}
            placeholder="Write a comment..."
            className="flex-1 bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF] placeholder-[#B9B1C8]/50 focus:outline-none focus:border-[#C7ADF5]"
          />
          <button 
            type="submit"
            className="p-2.5 rounded-xl bg-gradient-to-tr from-[#8061AD] to-[#C7ADF5] text-[#0D0B14] shadow"
          >
            <Send className="w-3.5 h-3.5 stroke-[2.5]" />
          </button>
        </form>
      </div>
    </div>
  );
}

function EditProfileModal({ userProfile, setUserProfile, onClose }) {
  const [name, setName] = useState(userProfile.name);
  const [bio, setBio] = useState(userProfile.bio);
  const [lookingFor, setLookingFor] = useState(userProfile.lookingFor);

  const handleSave = (e) => {
    e.preventDefault();
    setUserProfile(prev => ({ ...prev, name, bio, lookingFor }));
    localStorage.setItem('vibe_user_profile', JSON.stringify({ ...userProfile, name, bio, lookingFor }));
    onClose();
  };

  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <h3 className="text-base font-bold text-[#F7F3FF]">Edit Profile</h3>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSave} className="space-y-3">
          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Full Name</label>
            <input 
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF]"
              required
            />
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">Short Bio</label>
            <textarea 
              rows="2"
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl p-3 text-xs text-[#F7F3FF] resize-none"
            />
          </div>

          <div>
            <label className="text-xs font-medium text-[#B9B1C8] mb-1 block">What you are looking for</label>
            <input 
              type="text"
              value={lookingFor}
              onChange={(e) => setLookingFor(e.target.value)}
              className="w-full bg-[#191622] border border-[rgba(255,255,255,0.15)] rounded-xl px-3 py-2 text-xs text-[#F7F3FF]"
            />
          </div>

          <button 
            type="submit"
            className="w-full py-3 rounded-xl bg-gradient-to-r from-[#C7ADF5] to-[#8061AD] text-[#0D0B14] font-bold text-xs shadow"
          >
            Save Changes
          </button>
        </form>
      </div>
    </div>
  );
}

function SettingsModal({ onClose, onResetData }) {
  return (
    <div className="absolute inset-0 bg-[#0D0B14]/80 backdrop-blur-md z-50 flex items-center justify-center p-4">
      <div className="bg-[#211E2B] border border-[rgba(255,255,255,0.15)] rounded-3xl p-6 w-full max-w-sm shadow-2xl space-y-4">
        <div className="flex justify-between items-center">
          <h3 className="text-base font-bold text-[#F7F3FF]">Settings</h3>
          <button onClick={onClose} className="text-[#B9B1C8] hover:text-[#F7F3FF]">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-3">
          <div className="bg-[#191622] p-3 rounded-2xl border border-[rgba(255,255,255,0.08)] flex items-center justify-between">
            <span className="text-xs text-[#F7F3FF]">Dark Mode Theme</span>
            <span className="text-[10px] text-[#C8F36A] bg-[#C8F36A]/10 px-2 py-0.5 rounded-full">Default</span>
          </div>

          <div className="bg-[#191622] p-3 rounded-2xl border border-[rgba(255,255,255,0.08)] flex items-center justify-between">
            <span className="text-xs text-[#F7F3FF]">Simulated Anonymity</span>
            <span className="text-[10px] text-[#C7ADF5]">Active</span>
          </div>
        </div>

        <div className="pt-2">
          <button 
            onClick={onResetData}
            className="w-full py-3 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-400 font-bold text-xs hover:bg-rose-500/20 transition flex items-center justify-center space-x-2"
          >
            <LogOut className="w-4 h-4" />
            <span>Reset Demo & Onboarding</span>
          </button>
        </div>
      </div>
    </div>
  );
}
import { useSelector } from "react-redux";
import { useNavigate } from "react-router-dom";
import { RootState } from "src/store/store";

const UnAvailable: React.FC = () => {

  const navigate = useNavigate();
  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer.isLogged);

  const handleRefreshClick = () => {
    if (isLoggedIn) {
      navigate('/dashboard');
    } else {
      navigate('/login');
    }
  };

  return (
    <div
      style={{
        position: 'fixed',
        inset: 0,
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
      }}
    >
      <span
        style={{
          backgroundColor: 'var(--nav-bg)',
          padding: '20px',
          borderRadius: '6px',
        }}
      >
        <h1>Service Un-Available</h1>
        <button style={{marginLeft: '79%', padding: '5px 10px', marginTop: '5%'}} onClick={handleRefreshClick} >Refresh</button>
      </span>
    </div>
  );
};

export default UnAvailable;
